package model;

import java.util.ArrayList;
import model.enums.GamePhase;
import model.enums.MatchOutcome;

public class GameState {
    private int matchId;
    private volatile GamePhase gamePhase;
    private volatile int phaseId;
    private volatile int roundNumber;
    private int consecutiveFullRoundsWithoutDeath;
    private volatile MatchOutcome outcome;
    private ArrayList<Player> players;
    private NightState nightState;
    private DayVotingState dayVotingState;

    public GameState(int matchId, GamePhase gamePhase, int phaseId, int roundNumber, MatchOutcome outcome, ArrayList<Player> players) {
        this.matchId = matchId;
        this.gamePhase = gamePhase;
        this.phaseId = phaseId;
        this.roundNumber = roundNumber;
        this.consecutiveFullRoundsWithoutDeath = 0;
        this.outcome = outcome;
        this.players = (players != null) ? players : new ArrayList<>();
        this.nightState = new NightState();
        this.dayVotingState = new DayVotingState();
    }

    public void changePhase(GamePhase phase) {
        this.gamePhase = phase;
        this.phaseId++;
    }

    public Player findPlayerById(int playerId) {
        for (Player player : players) {
            if (player.getId() == playerId) {
                return player;
            }
        }
        return null;
    }

    public ArrayList<Player> getLivingPlayers() {
        ArrayList<Player> livingPlayers = new ArrayList<>();
        for (Player player : players) {
            if (player.isAlive()) {
                livingPlayers.add(player);
            }
        }
        return livingPlayers;
    }

    public boolean isFinished() {
        return this.outcome != null && this.outcome != MatchOutcome.ONGOING;
    }

    public int getMatchId() { return matchId; }

    public GamePhase getGamePhase() { return gamePhase; }

    public int getPhaseId() { return phaseId; }

    public void setPhaseId(int phaseId) { this.phaseId = phaseId; }

    public int getRoundNumber() { return roundNumber; }

    public void setRoundNumber(int roundNumber) { this.roundNumber = roundNumber; }

    public int getConsecutiveFullRoundsWithoutDeath() { return consecutiveFullRoundsWithoutDeath; }

    public void setConsecutiveFullRoundsWithoutDeath(int count) { this.consecutiveFullRoundsWithoutDeath = count; }

    public MatchOutcome getOutcome() { return outcome; }

    public void setOutcome(MatchOutcome outcome) { this.outcome = outcome; }

    public ArrayList<Player> getPlayers() { return new ArrayList<>(players); }

    public void setPlayers(ArrayList<Player> players) {
        this.players = (players != null) ? players : new ArrayList<>();
    }

    public NightState getNightState() { return nightState; }

    public DayVotingState getDayVotingState() { return dayVotingState; }
}
