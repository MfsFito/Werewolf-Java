package dao;

import dao.contracts.StatisticsDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import model.PlayerStatistics;
import util.ValidationUtil;

public class StatisticsDaoImpl extends BaseDao implements StatisticsDao {

    private static final String SQL_INSERT =
            "INSERT INTO player_statistics (account_id, total_matches, wins, losses, draws) "
            + "VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_FIND_BY_ID =
            "SELECT a.display_name, s.account_id, s.total_matches, s.wins, s.losses, s.draws "
            + "FROM player_statistics s JOIN player_accounts a ON a.account_id = s.account_id "
            + "WHERE s.account_id = ?";
    private static final String SQL_FIND_ALL =
            "SELECT a.display_name, s.account_id, s.total_matches, s.wins, s.losses, s.draws "
            + "FROM player_statistics s JOIN player_accounts a ON a.account_id = s.account_id "
            + "ORDER BY s.account_id ASC";
    private static final String SQL_UPDATE =
            "UPDATE player_statistics SET total_matches = ?, wins = ?, losses = ?, draws = ? "
            + "WHERE account_id = ?";
    private static final String SQL_DELETE =
            "DELETE FROM player_statistics WHERE account_id = ?";
    private static final String SQL_LEADERBOARD =
            "SELECT a.display_name, s.account_id, s.total_matches, s.wins, s.losses, s.draws "
            + "FROM player_statistics s JOIN player_accounts a ON a.account_id = s.account_id "
            + "WHERE a.status = 'ACTIVE' "
            + "ORDER BY s.wins DESC, "
            + "CASE WHEN s.total_matches = 0 THEN 0 "
            + "ELSE 1.0 * s.wins / s.total_matches END DESC, a.account_id ASC LIMIT ?";

    @Override
    public boolean insert(PlayerStatistics stats) throws SQLException {
        validateStatistics(stats);
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, stats.getAccountId());
            ps.setInt(2, stats.getTotalMatches());
            ps.setInt(3, stats.getWins());
            ps.setInt(4, stats.getLosses());
            ps.setInt(5, stats.getDraws());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public PlayerStatistics findById(int accountId) throws SQLException {
        ValidationUtil.checkPositive(accountId, "Account ID must be positive.");
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStatistics(rs) : null;
            }
        }
    }

    @Override
    public ArrayList<PlayerStatistics> findAll() throws SQLException {
        ArrayList<PlayerStatistics> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapStatistics(rs));
            }
        }
        return list;
    }

    @Override
    public boolean update(PlayerStatistics stats) throws SQLException {
        validateStatistics(stats);
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setInt(1, stats.getTotalMatches());
            ps.setInt(2, stats.getWins());
            ps.setInt(3, stats.getLosses());
            ps.setInt(4, stats.getDraws());
            ps.setInt(5, stats.getAccountId());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(int accountId) throws SQLException {
        ValidationUtil.checkPositive(accountId, "Account ID must be positive.");
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {
            ps.setInt(1, accountId);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public ArrayList<PlayerStatistics> getLeaderboard(int limit) throws SQLException {
        ValidationUtil.checkRange(limit, 1, 1000, "Leaderboard limit must be between 1 and 1000.");
        ArrayList<PlayerStatistics> leaderboard = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_LEADERBOARD)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    leaderboard.add(mapStatistics(rs));
                }
            }
        }
        return leaderboard;
    }

    private void validateStatistics(PlayerStatistics stats) {
        ValidationUtil.checkNotNull(stats, "Statistics must not be null.");
        ValidationUtil.checkPositive(stats.getAccountId(), "Account ID must be positive.");
        if (stats.getTotalMatches() < 0 || stats.getWins() < 0
                || stats.getLosses() < 0 || stats.getDraws() < 0) {
            throw new IllegalArgumentException("Nilai statistik tidak boleh negatif.");
        }
    }

    private PlayerStatistics mapStatistics(ResultSet rs) throws SQLException {
        return new PlayerStatistics(
            rs.getInt("account_id"),
            rs.getString("display_name"),
            rs.getInt("total_matches"),
            rs.getInt("wins"),
            rs.getInt("losses"),
            rs.getInt("draws")
        );
    }
}
