package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import model.PlayerStatistics;

public class StatisticsDao {
    public PlayerStatistics getPlayerStatistics(int accountId) throws SQLException {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be positive.");
        }

        String sql = "SELECT a.display_name, s.account_id, s.total_matches, s.wins, s.losses, s.draws "
                + "FROM player_statistics s JOIN player_accounts a ON a.account_id = s.account_id "
                + "WHERE s.account_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapStatistics(result) : null;
            }
        }
    }

    public ArrayList<PlayerStatistics> getLeaderboard() throws SQLException {
        return getLeaderboard(100);
    }

    public ArrayList<PlayerStatistics> getLeaderboard(int limit) throws SQLException {
        if (limit < 1 || limit > 1000) {
            throw new IllegalArgumentException("Leaderboard limit must be between 1 and 1000.");
        }

        String sql = "SELECT a.display_name, s.account_id, s.total_matches, s.wins, s.losses, s.draws "
                + "FROM player_statistics s JOIN player_accounts a ON a.account_id = s.account_id "
                + "WHERE a.status = 'ACTIVE' "
                + "ORDER BY s.wins DESC, "
                + "CASE WHEN s.total_matches = 0 THEN 0 "
                + "ELSE s.wins / s.total_matches END DESC, a.account_id ASC LIMIT ?";
        ArrayList<PlayerStatistics> leaderboard = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    leaderboard.add(mapStatistics(result));
                }
            }
        }
        return leaderboard;
    }

    private static PlayerStatistics mapStatistics(ResultSet result) throws SQLException {
        return new PlayerStatistics(
                result.getInt("account_id"),
                result.getString("display_name"),
                result.getInt("total_matches"),
                result.getInt("wins"),
                result.getInt("losses"),
                result.getInt("draws"));
    }
}
