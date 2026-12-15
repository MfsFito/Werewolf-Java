package model;

public class PlayerStatistics {
    private final int accountId;
    private final String displayName;
    private final int totalMatches;
    private final int wins;
    private final int losses;
    private final int draws;

    public PlayerStatistics(int accountId, int totalMatches, int wins, int losses, int draws) {
        this(accountId, null, totalMatches, wins, losses, draws);
    }

    public PlayerStatistics(
            int accountId,
            String displayName,
            int totalMatches,
            int wins,
            int losses,
            int draws) {
        this.accountId = accountId;
        this.displayName = displayName;
        this.totalMatches = totalMatches;
        this.wins = wins;
        this.losses = losses;
        this.draws = draws;
    }

    public int getAccountId() {
        return accountId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getTotalMatches() {
        return totalMatches;
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public int getDraws() {
        return draws;
    }

    public double calculateWinRate() {
        return totalMatches == 0 ? 0.0 : (double) wins * 100.0 / totalMatches;
    }

    public double getWinRate() {
        return calculateWinRate();
    }
}
