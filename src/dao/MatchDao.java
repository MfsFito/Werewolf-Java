package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import model.MatchResult;
import model.enums.Faction;
import model.enums.MatchOutcome;
import model.enums.RoleType;

public class MatchDao {
    public boolean saveResult(MatchResult result) throws SQLException {
        validateResult(result);
        try (Connection connection = DatabaseManager.getConnection()) {
            return insertMatch(connection, result) > 0;
        }
    }

    public boolean saveResult(
            MatchResult result,
            List<Integer> accountIds,
            List<Faction> factions,
            List<RoleType> roleTypes) throws SQLException {
        validateResult(result);
        validateParticipants(accountIds, factions, roleTypes);

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int databaseMatchId = insertMatch(connection, result);
                saveParticipants(connection, databaseMatchId, result, accountIds, factions, roleTypes);
                connection.commit();
                return true;
            } catch (SQLException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    public ArrayList<MatchResult> getHistory(int accountId) throws SQLException {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be positive.");
        }

        String sql = "SELECT m.match_id, m.winner, m.outcome, m.started_at, m.finished_at, "
                + "m.total_rounds FROM matches m "
                + "JOIN match_participants p ON p.match_id = m.match_id "
                + "WHERE p.account_id = ? ORDER BY m.finished_at DESC, m.match_id DESC";
        ArrayList<MatchResult> history = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Timestamp startedAt = result.getTimestamp("started_at");
                    Timestamp finishedAt = result.getTimestamp("finished_at");
                    String winnerValue = result.getString("winner");
                    history.add(new MatchResult(
                            result.getInt("match_id"),
                            winnerValue == null ? null : Faction.valueOf(winnerValue),
                            MatchOutcome.valueOf(result.getString("outcome")),
                            startedAt == null ? null : startedAt.toLocalDateTime(),
                            finishedAt == null ? null : finishedAt.toLocalDateTime(),
                            result.getInt("total_rounds")));
                }
            }
        }
        return history;
    }

    private static int insertMatch(Connection connection, MatchResult result) throws SQLException {
        String sql = "INSERT INTO matches "
                + "(source_match_id, winner, outcome, started_at, finished_at, total_rounds, duration_seconds) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, result.getMatchId());
            if (result.getWinner() == null) {
                statement.setNull(2, java.sql.Types.VARCHAR);
            } else {
                statement.setString(2, result.getWinner().name());
            }
            statement.setString(3, result.getOutcome().name());
            statement.setTimestamp(4, Timestamp.valueOf(result.getStartedAt()));
            statement.setTimestamp(5, Timestamp.valueOf(result.getFinishedAt()));
            statement.setInt(6, result.getTotalRounds());
            statement.setLong(7, result.getDuration().getSeconds());

            if (statement.executeUpdate() != 1) {
                throw new SQLException("Database did not save the match result.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Database did not return the saved match ID.");
                }
                return keys.getInt(1);
            }
        }
    }

    private static void saveParticipants(
            Connection connection,
            int databaseMatchId,
            MatchResult result,
            List<Integer> accountIds,
            List<Faction> factions,
            List<RoleType> roleTypes) throws SQLException {
        String insertSql = "INSERT INTO match_participants "
                + "(match_id, account_id, faction, role_type, individual_result) VALUES (?, ?, ?, ?, ?)";
        String statisticsSql = "UPDATE player_statistics SET "
                + "total_matches = total_matches + 1, "
                + "wins = wins + ?, losses = losses + ?, draws = draws + ?, "
                + "hero_wins = hero_wins + ?, villain_wins = villain_wins + ? "
                + "WHERE account_id = ?";

        try (PreparedStatement insert = connection.prepareStatement(insertSql);
                PreparedStatement updateStatistics = connection.prepareStatement(statisticsSql)) {
            for (int i = 0; i < accountIds.size(); i++) {
                int accountId = accountIds.get(i);
                Faction faction = factions.get(i);
                RoleType roleType = roleTypes.get(i);
                String individualResult = result.getOutcome() == MatchOutcome.DRAW
                        ? "DRAW"
                        : (faction == result.getWinner() ? "WIN" : "LOSS");

                insert.setInt(1, databaseMatchId);
                insert.setInt(2, accountId);
                insert.setString(3, faction.name());
                insert.setString(4, roleType.name());
                insert.setString(5, individualResult);
                insert.executeUpdate();

                boolean won = "WIN".equals(individualResult);
                updateStatistics.setInt(1, won ? 1 : 0);
                updateStatistics.setInt(2, "LOSS".equals(individualResult) ? 1 : 0);
                updateStatistics.setInt(3, "DRAW".equals(individualResult) ? 1 : 0);
                updateStatistics.setInt(4, won && faction == Faction.HERO ? 1 : 0);
                updateStatistics.setInt(5, won && faction == Faction.VILLAIN ? 1 : 0);
                updateStatistics.setInt(6, accountId);
                if (updateStatistics.executeUpdate() != 1) {
                    throw new SQLException("Statistics row is missing for account ID " + accountId + ".");
                }
            }
        }
    }

    private static void validateResult(MatchResult result) {
        if (result == null || result.getOutcome() == null
                || result.getOutcome() == MatchOutcome.ONGOING
                || result.getMatchId() <= 0
                || result.getStartedAt() == null || result.getFinishedAt() == null
                || result.getTotalRounds() < 0) {
            throw new IllegalArgumentException("A completed match result with timestamps is required.");
        }
        if ((result.getOutcome() == MatchOutcome.HERO_WIN && result.getWinner() != Faction.HERO)
                || (result.getOutcome() == MatchOutcome.VILLAIN_WIN && result.getWinner() != Faction.VILLAIN)
                || (result.getOutcome() == MatchOutcome.DRAW && result.getWinner() != null)) {
            throw new IllegalArgumentException("Winner and outcome do not agree.");
        }
    }

    private static void validateParticipants(
            List<Integer> accountIds,
            List<Faction> factions,
            List<RoleType> roleTypes) {
        if (accountIds == null || factions == null || roleTypes == null
                || accountIds.isEmpty()
                || accountIds.size() != factions.size()
                || accountIds.size() != roleTypes.size()) {
            throw new IllegalArgumentException("Participant account IDs, factions, and roles must align.");
        }

        ArrayList<Integer> uniqueAccountIds = new ArrayList<>();
        for (int i = 0; i < accountIds.size(); i++) {
            Integer accountId = accountIds.get(i);
            if (accountId == null || accountId <= 0 || factions.get(i) == null || roleTypes.get(i) == null
                    || uniqueAccountIds.contains(accountId)) {
                throw new IllegalArgumentException("Each match participant must be valid and unique.");
            }
            uniqueAccountIds.add(accountId);
        }
    }

    private static void rollback(Connection connection, SQLException original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }
}
