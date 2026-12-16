package model;

import model.enums.DeathCause;

public class DeathEvent {
    private final int targetId;
    private final DeathCause cause;
    private boolean blocked;

    public DeathEvent(int targetId, DeathCause cause) {
        this(targetId, cause, false);
    }
 
    public DeathEvent(int targetId, DeathCause cause, boolean blocked) {
        this.targetId = targetId;
        this.cause = cause;
        this.blocked = blocked;
    }

    public boolean isBlockable() {
        return cause != DeathCause.DAY_EXECUTION && cause != DeathCause.DISCONNECT;
    }

    public int getTargetId() { return targetId; }

    public DeathCause getCause() { return cause; }

    public boolean isBlocked() { return blocked; }

    public void setBlocked(boolean blocked) { this.blocked = blocked; }
}
