package service;

import dao.PlayerProfileDaoImpl;
import dao.contracts.PlayerProfileDao;
import java.sql.SQLException;
import model.PlayerProfile;

public class PlayerProfileService {

    private final PlayerProfileDao profileDao;

    public PlayerProfileService() {
        this(new PlayerProfileDaoImpl());
    }

    public PlayerProfileService(PlayerProfileDao profileDao) {
        if (profileDao == null) {
            throw new IllegalArgumentException("PlayerProfileDao tidak boleh null.");
        }
        this.profileDao = profileDao;
    }

    public PlayerProfile getProfile(int accountId) {
        if (accountId <= 0) {
            return null;
        }
        try {
            return profileDao.findByAccountId(accountId);
        } catch (SQLException e) {
            System.err.println("Gagal mengambil profil pemain: " + e.getMessage());
            return null;
        }
    }

    public boolean changeAvatar(int accountId, int avatarIndex) {
        if (accountId <= 0 || avatarIndex < 1 || avatarIndex > 12) {
            return false;
        }
        try {
            return profileDao.updateAvatarIndex(accountId, avatarIndex);
        } catch (SQLException e) {
            System.err.println("Gagal memperbarui avatar pemain: " + e.getMessage());
            return false;
        }
    }
}
