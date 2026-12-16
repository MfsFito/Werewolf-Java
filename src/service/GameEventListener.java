package service;

import java.util.ArrayList;
import model.DeathEvent;
import model.GameState;
import model.MatchResult;
import model.enums.GamePhase;

public interface GameEventListener {
    default void onRolesAssigned(GameState state) {
    }

    void onPhaseChanged(GamePhase phase, int roundNumber, int phaseId, int durationSeconds);

    void onEliminationsResolved(GamePhase phase, ArrayList<DeathEvent> events);

    void onPrivateNotice(int playerId, String message);

    void onMatchFinished(MatchResult result);
}
