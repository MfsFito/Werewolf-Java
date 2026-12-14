package model;

import java.time.Duration;
import java.time.LocalDateTime;
import model.enums.Faction;
import model.enums.MatchOutcome;

public class MatchResult {
    private int matchId;
    private Faction winner;
    private MatchOutcome outcome;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private int totalRounds;

    public MatchResult(int matchId, Faction winner, MatchOutcome outcome, LocalDateTime startedAt, LocalDateTime finishedAt, int totalRounds) {
        this.matchId = matchId;
        this.winner = winner;
        this.outcome = outcome;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.totalRounds = totalRounds;
    }

    public Duration getDuration() {
        if (startedAt == null || finishedAt == null) {
            return Duration.ZERO;
        }
        return Duration.between(startedAt, finishedAt);
    }

    public int getMatchId() { return matchId; }
    public Faction getWinner() { return winner; }
    public MatchOutcome getOutcome() { return outcome; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public int getTotalRounds() { return totalRounds; }
}
