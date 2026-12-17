package service;

import java.util.ArrayList;
import model.DeathEvent;
import model.GameState;
import model.MatchResult;
import model.enums.GamePhase;
import model.enums.RoleType;

public interface GameEventListener {
    default void onRolesAssigned(GameState state) {
    }

    void onPhaseChanged(GamePhase phase, int roundNumber, int phaseId, int durationSeconds);

    void onEliminationsResolved(GamePhase phase, ArrayList<DeathEvent> events);

    default void onSeerInspection(int seerId, String targetName, RoleType detectedRole) {
        String roleCode = detectedRole == null ? "UNKNOWN" : detectedRole.name();
        onPrivateNotice(seerId, "Role " + targetName + ": " + roleCode + ".");
    }

    void onPrivateNotice(int playerId, String message);

    void onMatchFinished(MatchResult result);
}
