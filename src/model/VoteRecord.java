package model;

import model.enums.VoteType;

public class VoteRecord {
    private int voterId;
    private int targetId;
    private VoteType voteType;
    private boolean locked;
    private int interactionCount;

    public VoteRecord(int voterId, int targetId, VoteType voteType) {
        this.voterId = voterId;
        this.targetId = targetId;
        this.voteType = voteType;
        this.locked = false;
        this.interactionCount = 1;
    }

    public void selectedTarget(int targetId) {
        if (this.locked) {
            return;
        }
        this.targetId = targetId;
        this.interactionCount++;
        if (this.interactionCount >= 2) {
            this.locked = true;
        }
    }

    public void lockedVote() { this.locked = true; }

    public int getVoterId() { return voterId; }

    public int getTargetId() { return targetId; }

    public VoteType getVoteType() { return voteType; }

    public boolean isLocked() { return locked; }

    public int getInteractionCount() { return interactionCount; }
}
