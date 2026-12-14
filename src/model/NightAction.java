package model;

import model.enums.ActionType;

public class NightAction {
    private int requestId;
    private int actorId;
    private int targetId;
    private final ActionType actionType;
    private int roundNumber;
    private int phaseId;

    public NightAction(int requestId, int actorId, int targetId, ActionType actionType, int roundNumber, int phaseId) {
        this.requestId = requestId;
        this.actorId = actorId;
        this.targetId = targetId;
        this.actionType = actionType;
        this.roundNumber = roundNumber;
        this.phaseId = phaseId;
    }

    public boolean belongsToPhase(int phaseId) {
        return this.phaseId == phaseId;
    }

    public int getRequestId() { return requestId; }

    public int getActorId() { return actorId; }

    public int getTargetId() { return targetId; }

    public ActionType getActionType() { return actionType; }

    public int getRoundNumber() { return roundNumber; }

    public int getPhaseId() { return phaseId; }
}
