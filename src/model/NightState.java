package model;

import java.util.ArrayList;

public class NightState {
    private ArrayList<NightAction> actions;
    private ArrayList<VoteRecord> werewolfVotes;
    private int guardianTargetId;
    private int framerTargetId;
    private boolean protectionActive;

    public NightState() {
        this.actions = new ArrayList<>();
        this.werewolfVotes = new ArrayList<>();
        resetForNextNight();
    }

    public NightState(int guardianTargetId, int framerTargetId, boolean protectionActive) {
        this.actions = new ArrayList<>();
        this.werewolfVotes = new ArrayList<>();
        this.guardianTargetId = guardianTargetId;
        this.framerTargetId = framerTargetId;
        this.protectionActive = protectionActive;
    }

    public void addAction(NightAction action) {
        if (action == null) {
            return;
        }
        this.actions.add(action);
    }

    public void submitWerewolfVote(VoteRecord vote) {
        if (vote == null) {
            return;
        }
        for (int i = 0; i < werewolfVotes.size(); i++) {
            if (werewolfVotes.get(i).getVoterId() == vote.getVoterId()) {
                werewolfVotes.set(i, vote);
                return;
            }
        }
        werewolfVotes.add(vote);
    }

    public int resolveWerewolfTarget() {
        int electedTargetId = -1;
        int maxVotes = 0;
        boolean isTie = false;

        for (VoteRecord vote : werewolfVotes) {
            int targetId = vote.getTargetId();
            if (targetId <= 0) {
                continue;
            }

            int count = countWerewolfVotesFor(targetId);

            if (count > maxVotes) {
                maxVotes = count;
                electedTargetId = targetId;
                isTie = false;
            } else if (count == maxVotes && targetId != electedTargetId) {
                isTie = true;
            }
        }

        return isTie ? -1 : electedTargetId;
    }

    private int countWerewolfVotesFor(int targetId) {
        int count = 0;
        for (VoteRecord vote : werewolfVotes) {
            if (vote.getTargetId() == targetId) {
                count++;
            }
        }
        return count;
    }

    public void removeVotesFor(int playerId) {
        for (int i = werewolfVotes.size() - 1; i >= 0; i--) {
            VoteRecord vote = werewolfVotes.get(i);
            if (vote.getVoterId() == playerId || vote.getTargetId() == playerId) {
                werewolfVotes.remove(i);
            }
        }
    }

    public void resetForNextNight() {
        this.actions.clear();
        this.werewolfVotes.clear();
        this.guardianTargetId = -1;
        this.framerTargetId = -1;
        this.protectionActive = false;
    }

    public ArrayList<NightAction> getActions() { return actions; }

    public ArrayList<VoteRecord> getWerewolfVotes() { return werewolfVotes; }

    public int getGuardianTargetId() { return guardianTargetId; }

    public void setGuardianTargetId(int guardianTargetId) { this.guardianTargetId = guardianTargetId; }

    public int getFramerTargetId() { return framerTargetId; }

    public void setFramerTargetId(int framerTargetId) { this.framerTargetId = framerTargetId; }

    public boolean isProtectionActive() { return protectionActive; }

    public void setProtectionActive(boolean protectionActive) { this.protectionActive = protectionActive; }
}
