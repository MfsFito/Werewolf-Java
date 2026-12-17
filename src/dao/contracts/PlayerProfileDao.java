package dao.contracts;

import java.sql.SQLException;
import model.PlayerProfile;

public interface PlayerProfileDao {

    PlayerProfile findByAccountId(int accountId) throws SQLException;

    boolean updateAvatarIndex(int accountId, int avatarIndex) throws SQLException;
}
