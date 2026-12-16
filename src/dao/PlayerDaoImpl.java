package dao;

import dao.contracts.PlayerDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import model.PlayerAccount;
import model.enums.AccountStatus;
import util.ValidationUtil;

public class PlayerDaoImpl extends BaseDao implements PlayerDao {

    private static final String SQL_INSERT =
            "INSERT INTO player_accounts (username, display_name, password_hash, password_salt, status) "
            + "VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_INSERT_INITIAL_STATS =
            "INSERT INTO player_statistics (account_id) VALUES (?)";
    private static final String SQL_FIND_BY_ID =
            "SELECT account_id, username, display_name, password_hash, password_salt, status, created_at "
            + "FROM player_accounts WHERE account_id = ?";
    private static final String SQL_FIND_BY_USERNAME =
            "SELECT account_id, username, display_name, password_hash, password_salt, status, created_at "
            + "FROM player_accounts WHERE username = ?";
    private static final String SQL_FIND_ALL =
            "SELECT account_id, username, display_name, password_hash, password_salt, status, created_at "
            + "FROM player_accounts ORDER BY account_id ASC";
    private static final String SQL_UPDATE =
            "UPDATE player_accounts SET username = ?, display_name = ?, status = ? WHERE account_id = ?";
    private static final String SQL_UPDATE_STATUS =
            "UPDATE player_accounts SET status = ? WHERE account_id = ?";
    private static final String SQL_DELETE =
            "DELETE FROM player_accounts WHERE account_id = ?";

    @Override
    public boolean insert(PlayerAccount account) throws SQLException {
        validateNewAccount(account);

        byte[] hash = account.getPasswordHash();
        byte[] salt = account.getPasswordSalt();
        Connection conn = null;

        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            int accountId = insertAccount(conn, account, hash, salt);
            insertInitialStatistics(conn, accountId);

            conn.commit();
            return true;
        } catch (SQLException e) {
            rollback(conn);
            if (isDuplicateKey(e)) {
                return false;
            }
            throw e;
        } catch (RuntimeException e) {
            rollback(conn);
            throw e;
        } finally {
            close(conn);
            Arrays.fill(hash, (byte) 0);
            Arrays.fill(salt, (byte) 0);
        }
    }

    @Override
    public PlayerAccount findById(int accountId) throws SQLException {
        ValidationUtil.checkPositive(accountId, "Account ID must be positive.");
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAccount(rs) : null;
            }
        }
    }

    @Override
    public ArrayList<PlayerAccount> findAll() throws SQLException {
        ArrayList<PlayerAccount> accounts = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                accounts.add(mapAccount(rs));
            }
        }
        return accounts;
    }

    @Override
    public boolean update(PlayerAccount account) throws SQLException {
        ValidationUtil.checkNotNull(account, "Account must not be null.");
        ValidationUtil.checkPositive(account.getId(), "Account ID must be positive.");
        String username = ValidationUtil.checkNotBlank(account.getUsername(), "Username must not be empty.");
        String displayName = ValidationUtil.checkNotBlank(account.getDisplayName(), "Display name must not be empty.");
        ValidationUtil.checkNotNull(account.getStatus(), "Account status must not be null.");

        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, username);
            ps.setString(2, displayName);
            ps.setString(3, account.getStatus().name());
            ps.setInt(4, account.getId());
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
    public PlayerAccount findByUsername(String username) throws SQLException {
        String cleanUsername = ValidationUtil.checkNotBlank(username, "Username must not be empty.");
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USERNAME)) {
            ps.setString(1, cleanUsername);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAccount(rs) : null;
            }
        }
    }

    @Override
    public boolean updateStatus(int accountId, AccountStatus status) throws SQLException {
        ValidationUtil.checkPositive(accountId, "Account ID must be positive.");
        ValidationUtil.checkNotNull(status, "Account status must not be null.");
        try (Connection conn = DatabaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setInt(2, accountId);
            return ps.executeUpdate() == 1;
        }
    }

    private void validateNewAccount(PlayerAccount account) {
        ValidationUtil.checkNotNull(account, "Account must not be null.");
        ValidationUtil.checkNotBlank(account.getUsername(), "Username must not be empty.");
        ValidationUtil.checkNotBlank(account.getDisplayName(), "Display name must not be empty.");

        byte[] hash = account.getPasswordHash();
        byte[] salt = account.getPasswordSalt();
        if (hash == null || hash.length != 32 || salt == null || salt.length != 16) {
            throw new IllegalArgumentException("Password hash dan salt tidak valid.");
        }
    }

    private int insertAccount(
            Connection conn,
            PlayerAccount account,
            byte[] hash,
            byte[] salt
    ) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, account.getUsername().trim());
            ps.setString(2, account.getDisplayName().trim());
            ps.setBytes(3, hash);
            ps.setBytes(4, salt);
            ps.setString(5, account.getStatus().name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Database tidak mengembalikan account_id baru.");
    }

    private void insertInitialStatistics(Connection conn, int accountId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_INITIAL_STATS)) {
            ps.setInt(1, accountId);
            ps.executeUpdate();
        }
    }

    private PlayerAccount mapAccount(ResultSet rs) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        String statusText = rs.getString("status");
        AccountStatus status = statusText == null ? AccountStatus.ACTIVE : AccountStatus.valueOf(statusText);

        return new PlayerAccount(
            rs.getInt("account_id"),
            rs.getString("username"),
            rs.getString("display_name"),
            rs.getBytes("password_hash"),
            rs.getBytes("password_salt"),
            status,
            createdAt == null ? null : createdAt.toLocalDateTime()
        );
    }
}
