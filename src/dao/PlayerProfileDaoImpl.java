package dao;

import dao.contracts.PlayerProfileDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import model.PlayerProfile;
import model.enums.AccountStatus;

/** DAO untuk membaca statistik publik dan menyimpan pilihan avatar pemain. */
public class PlayerProfileDaoImpl implements PlayerProfileDao {

    private static final String SQL_PROFILE =
        "SELECT a.account_id, a.username, a.display_name, a.status, "
        + "COALESCE(p.avatar_index, MOD(a.account_id - 1, 12) + 1) AS avatar_index, "
        + "COALESCE(s.total_matches, 0) AS total_matches, "
        + "COALESCE(s.wins, 0) AS wins, "
        + "COALESCE(s.draws, 0) AS draws, "
        + "COALESCE(s.losses, 0) AS losses, "
        + "COALESCE(s.hero_wins, 0) AS hero_wins, "
        + "COALESCE(s.villain_wins, 0) AS villain_wins "
        + "FROM player_accounts a "
        + "LEFT JOIN player_statistics s ON s.account_id = a.account_id "
        + "LEFT JOIN player_profile_preferences p ON p.account_id = a.account_id "
        + "WHERE a.account_id = ?";

    private static final String SQL_INSERT_DEFAULT_AVATAR =
        "INSERT IGNORE INTO player_profile_preferences (account_id, avatar_index) VALUES (?, ?)";

    private static final String SQL_MOST_PLAYED_ROLE =
        "SELECT role_type, COUNT(*) AS played_count "
        + "FROM match_participants WHERE account_id = ? "
        + "GROUP BY role_type ORDER BY played_count DESC, role_type ASC LIMIT 1";

    private static final String SQL_UPDATE_AVATAR =
        "INSERT INTO player_profile_preferences (account_id, avatar_index) VALUES (?, ?) "
        + "ON DUPLICATE KEY UPDATE avatar_index = VALUES(avatar_index)";

    @Override
    public PlayerProfile findByAccountId(int accountId) throws SQLException {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID harus positif.");
        }

        try (Connection connection = DatabaseManager.getConnection()) {
            // Avatar pertama dipilih secara acak satu kali, lalu disimpan agar konsisten.
            try (PreparedStatement avatarStatement = connection.prepareStatement(SQL_INSERT_DEFAULT_AVATAR)) {
                avatarStatement.setInt(1, accountId);
                avatarStatement.setInt(2, ThreadLocalRandom.current().nextInt(1, 13));
                avatarStatement.executeUpdate();
            }

            int foundAccountId;
            String username;
            String displayName;
            AccountStatus status;
            int avatarIndex;
            int totalMatches;
            int wins;
            int draws;
            int losses;
            int heroWins;
            int villainWins;

            try (PreparedStatement statement = connection.prepareStatement(SQL_PROFILE)) {
                statement.setInt(1, accountId);

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        return null;
                    }

                    foundAccountId = result.getInt("account_id");
                    username = result.getString("username");
                    displayName = result.getString("display_name");
                    String statusText = result.getString("status");
                    status = statusText == null
                        ? AccountStatus.ACTIVE
                        : AccountStatus.valueOf(statusText.trim().toUpperCase(Locale.ROOT));
                    avatarIndex = result.getInt("avatar_index");
                    totalMatches = result.getInt("total_matches");
                    wins = result.getInt("wins");
                    draws = result.getInt("draws");
                    losses = result.getInt("losses");
                    heroWins = result.getInt("hero_wins");
                    villainWins = result.getInt("villain_wins");
                }
            }

            String mostPlayedRole = "";
            int mostPlayedRoleCount = 0;

            try (PreparedStatement roleStatement = connection.prepareStatement(SQL_MOST_PLAYED_ROLE)) {
                roleStatement.setInt(1, accountId);

                try (ResultSet roleResult = roleStatement.executeQuery()) {
                    if (roleResult.next()) {
                        mostPlayedRole = roleResult.getString("role_type");
                        mostPlayedRoleCount = roleResult.getInt("played_count");
                    }
                }
            }

            return new PlayerProfile(
                foundAccountId,
                username,
                displayName,
                status,
                avatarIndex,
                totalMatches,
                wins,
                draws,
                losses,
                heroWins,
                villainWins,
                mostPlayedRole,
                mostPlayedRoleCount
            );
        }
    }

    @Override
    public boolean updateAvatarIndex(int accountId, int avatarIndex) throws SQLException {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID harus positif.");
        }
        if (avatarIndex < 1 || avatarIndex > 12) {
            throw new IllegalArgumentException("Avatar harus berada pada rentang 1 sampai 12.");
        }

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_AVATAR)) {
            statement.setInt(1, accountId);
            statement.setInt(2, avatarIndex);
            return statement.executeUpdate() > 0;
        }
    }
}
