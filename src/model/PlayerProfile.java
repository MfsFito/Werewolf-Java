package model;

import model.enums.AccountStatus;

/**
 * Data profil publik pemain. Tidak menyimpan password atau credential.
 */
public class PlayerProfile {

    private final int accountId;
    private final String username;
    private final String displayName;
    private final AccountStatus status;
    private final int avatarIndex;
    private final int totalMatches;
    private final int wins;
    private final int draws;
    private final int losses;
    private final int heroWins;
    private final int villainWins;
    private final String mostPlayedRole;
    private final int mostPlayedRoleCount;

    public PlayerProfile(
            int accountId,
            String username,
            String displayName,
            AccountStatus status,
            int avatarIndex,
            int totalMatches,
            int wins,
            int draws,
            int losses,
            int heroWins,
            int villainWins,
            String mostPlayedRole,
            int mostPlayedRoleCount
    ) {
        this.accountId = accountId;
        this.username = username == null ? "" : username;
        this.displayName = displayName == null ? "Pemain" : displayName;
        this.status = status == null ? AccountStatus.ACTIVE : status;
        this.avatarIndex = avatarIndex < 1 || avatarIndex > 12 ? 1 : avatarIndex;
        this.totalMatches = Math.max(0, totalMatches);
        this.wins = Math.max(0, wins);
        this.draws = Math.max(0, draws);
        this.losses = Math.max(0, losses);
        this.heroWins = Math.max(0, heroWins);
        this.villainWins = Math.max(0, villainWins);
        this.mostPlayedRole = mostPlayedRole == null ? "" : mostPlayedRole;
        this.mostPlayedRoleCount = Math.max(0, mostPlayedRoleCount);
    }

    public int getAccountId() { return accountId; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public AccountStatus getStatus() { return status; }
    public int getAvatarIndex() { return avatarIndex; }
    public int getTotalMatches() { return totalMatches; }
    public int getWins() { return wins; }
    public int getDraws() { return draws; }
    public int getLosses() { return losses; }
    public int getHeroWins() { return heroWins; }
    public int getVillainWins() { return villainWins; }
    public String getMostPlayedRole() { return mostPlayedRole; }
    public int getMostPlayedRoleCount() { return mostPlayedRoleCount; }

    public double getWinRate() {
        return totalMatches == 0 ? 0.0 : (double) wins * 100.0 / totalMatches;
    }

    public String getMostSuccessfulFaction() {
        if (heroWins == 0 && villainWins == 0) {
            return "Belum ada kemenangan";
        }
        if (heroWins == villainWins) {
            return "Seimbang";
        }
        return heroWins > villainWins ? "Hero" : "Villain";
    }
}
