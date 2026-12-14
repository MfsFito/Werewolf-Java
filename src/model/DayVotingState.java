package model;

import java.util.ArrayList;
import model.enums.VoteType;

public class DayVotingState {
    private ArrayList<VoteRecord> votes;
    private int lockedCount;

    public DayVotingState() {
        this.votes = new ArrayList<>();
        this.lockedCount = 0;
    }

    public DayVotingState(ArrayList<VoteRecord> votes, int lockedCount) {
        this.votes = (votes != null) ? votes : new ArrayList<>();
        this.lockedCount = lockedCount;
    }

    public boolean submitVote(VoteRecord vote) {
        if (vote == null) {
            return false;
        }

        int existingIndex = findVoteIndexByVoter(vote.getVoterId());
        if (existingIndex != -1) {
            if (votes.get(existingIndex).isLocked()) {
                return false;
            }
            votes.set(existingIndex, vote);
        } else {
            votes.add(vote);
        }

        if (vote.isLocked()) {
            lockedCount++;
        }
        return true;
    }

    public boolean castVote(int voterId, int targetId) {
        VoteRecord existing = findVoteByVoter(voterId);
        if (existing != null) {
            if (existing.isLocked()) {
                return false;
            }
            existing.selectedTarget(targetId);
            if (existing.isLocked()) {
                lockedCount++;
            }
            return true;
        }

        votes.add(new VoteRecord(voterId, targetId, VoteType.DAY_LYNCH));
        return true;
    }

    public int resolveVote() {
        int electedTargetId = -1;
        int maxVotes = 0;
        boolean isTie = false;

        for (VoteRecord vote : votes) {
            int targetId = vote.getTargetId();
            if (targetId <= 0) {
                continue;
            }

            int count = countVotesFor(targetId);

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

    public int countVotesFor(int targetId) {
        int count = 0;
        for (VoteRecord vote : votes) {
            if (vote.getTargetId() == targetId) {
                count++;
            }
        }
        return count;
    }

    public int getValidVoteCount() {
        int count = 0;
        for (VoteRecord vote : votes) {
            if (vote.getTargetId() > 0) {
                count++;
            }
        }
        return count;
    }

    public VoteRecord findVoteByVoter(int voterId) {
        int index = findVoteIndexByVoter(voterId);
        return (index != -1) ? votes.get(index) : null;
    }

    private int findVoteIndexByVoter(int voterId) {
        for (int i = 0; i < votes.size(); i++) {
            if (votes.get(i).getVoterId() == voterId) {
                return i;
            }
        }
        return -1;
    }

    public void reset() {
        this.votes.clear();
        this.lockedCount = 0;
    }

    public ArrayList<VoteRecord> getVotes() { return votes; }

    public int getLockedCount() { return lockedCount; }
}
