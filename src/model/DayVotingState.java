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
        return castVote(vote.getVoterId(), vote.getTargetId());
    }

    public boolean castVote(int voterId, int targetId) {
        if (voterId <= 0 || targetId <= 0 || voterId == targetId) {
            return false;
        }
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

    public void removeVotesFor(int playerId) {
        for (int i = votes.size() - 1; i >= 0; i--) {
            VoteRecord vote = votes.get(i);
            if (vote.getVoterId() != playerId && vote.getTargetId() != playerId) {
                continue;
            }
            if (vote.isLocked() && lockedCount > 0) {
                lockedCount--;
            }
            votes.remove(i);
        }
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
