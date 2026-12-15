package model;

import java.time.LocalDateTime;
import java.util.Arrays;
import model.enums.AccountStatus;

public class PlayerAccount {
    private final int id;
    private final String username;
    private final String displayName;
    private final byte[] passwordHash;
    private final byte[] passwordSalt;
    private AccountStatus status;
    private final LocalDateTime createdAt;

    public PlayerAccount(int id, String username, String displayName, AccountStatus status) {
        this(id, username, displayName, null, null, status, null);
    }

    public PlayerAccount(
            int id,
            String username,
            String displayName,
            byte[] passwordHash,
            byte[] passwordSalt,
            AccountStatus status,
            LocalDateTime createdAt) {
        if (username == null || displayName == null || status == null) {
            throw new IllegalArgumentException("Account identity and status must not be null.");
        }
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash == null ? null : passwordHash.clone();
        this.passwordSalt = passwordSalt == null ? null : passwordSalt.clone();
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public byte[] getPasswordHash() {
        return passwordHash == null ? null : passwordHash.clone();
    }

    public byte[] getPasswordSalt() {
        return passwordSalt == null ? null : passwordSalt.clone();
    }

    public void clearCredentials() {
        if (passwordHash != null) {
            Arrays.fill(passwordHash, (byte) 0);
        }
        if (passwordSalt != null) {
            Arrays.fill(passwordSalt, (byte) 0);
        }
    }

    public AccountStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public void setStatus(AccountStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Account status must not be null.");
        }
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
