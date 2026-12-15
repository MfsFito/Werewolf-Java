package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import model.PlayerAccount;
import model.enums.AccountStatus;

public class PlayerDao {
    public boolean register(PlayerAccount account) throws SQLException {
        if (account == null) {
            throw new IllegalArgumentException("Account must not be null.");
        }
        byte[] passwordHash = account.getPasswordHash();
        byte[] passwordSalt = account.getPasswordSalt();
        if (account.getUsername().trim().isEmpty() || account.getDisplayName().trim().isEmpty()
                || passwordHash == null || passwordHash.length != 32
                || passwordSalt == null || passwordSalt.length != 16) {
            throw new IllegalArgumentException("Account details and PBKDF2 credentials are required.");
        }

        String insertAccount = "INSERT INTO player_accounts "
                + "(username, display_name, password_hash, password_salt, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        String insertStatistics = "INSERT INTO player_statistics (account_id) VALUES (?)";

        try {
            try (Connection connection = DatabaseManager.getConnection()) {
                connection.setAutoCommit(false);
                try (PreparedStatement accountStatement = connection.prepareStatement(
                        insertAccount, Statement.RETURN_GENERATED_KEYS)) {
                    accountStatement.setString(1, account.getUsername());
                    accountStatement.setString(2, account.getDisplayName());
                    accountStatement.setBytes(3, passwordHash);
                    accountStatement.setBytes(4, passwordSalt);
                    accountStatement.setString(5, account.getStatus().name());

                    if (accountStatement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }

                    int accountId;
                    try (ResultSet keys = accountStatement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Database did not return the new account ID.");
                        }
                        accountId = keys.getInt(1);
                    }

                    try (PreparedStatement statisticsStatement = connection.prepareStatement(insertStatistics)) {
                        statisticsStatement.setInt(1, accountId);
                        statisticsStatement.executeUpdate();
                    }
                    connection.commit();
                    return true;
                } catch (SQLException e) {
                    rollback(connection, e);
                    if (isDuplicateKey(e)) {
                        return false;
                    }
                    throw e;
                }
            }
        } finally {
            java.util.Arrays.fill(passwordHash, (byte) 0);
            java.util.Arrays.fill(passwordSalt, (byte) 0);
        }
    }

    public PlayerAccount findByUsername(String username) throws SQLException {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username must not be empty.");
        }

        String sql = "SELECT account_id, username, display_name, password_hash, password_salt, "
                + "status, created_at FROM player_accounts WHERE username = ?";
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username.trim());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapAccount(result) : null;
            }
        }
    }

    public PlayerAccount findById(int accountId) throws SQLException {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be positive.");
        }

        String sql = "SELECT account_id, username, display_name, password_hash, password_salt, "
                + "status, created_at FROM player_accounts WHERE account_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapAccount(result) : null;
            }
        }
    }

    public boolean updateStatus(int accountId, AccountStatus status) throws SQLException {
        if (accountId <= 0 || status == null) {
            throw new IllegalArgumentException("A positive account ID and status are required.");
        }

        String sql = "UPDATE player_accounts SET status = ? WHERE account_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, accountId);
            return statement.executeUpdate() == 1;
        }
    }

    private static PlayerAccount mapAccount(ResultSet result) throws SQLException {
        java.sql.Timestamp createdAt = result.getTimestamp("created_at");
        return new PlayerAccount(
                result.getInt("account_id"),
                result.getString("username"),
                result.getString("display_name"),
                result.getBytes("password_hash"),
                result.getBytes("password_salt"),
                AccountStatus.valueOf(result.getString("status")),
                createdAt == null ? null : createdAt.toLocalDateTime());
    }

    private static boolean isDuplicateKey(SQLException exception) {
        return exception.getErrorCode() == 1062;
    }

    private static void rollback(Connection connection, SQLException original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }
}
