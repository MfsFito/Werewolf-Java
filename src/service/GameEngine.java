package service;

import dao.MatchDao;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Random;
import model.DayVotingState;
import model.DeathEvent;
import model.GameState;
import model.MatchResult;
import model.NightAction;
import model.NightState;
import model.Player;
import model.Room;
import model.VoteRecord;
import model.enums.ActionType;
import model.enums.DeathCause;
import model.enums.Faction;
import model.enums.GamePhase;
import model.enums.MatchOutcome;
import model.enums.RoleType;
import model.roles.FramerRole;
import model.roles.GuardianRole;
import model.roles.HunterRole;
import model.roles.Role;
import model.roles.SeerRole;
import model.roles.VillagerRole;
import model.roles.WerewolfRole;

public class GameEngine {
    private GameState state;
    private PhaseTimer phaseTimer;
    private ChatService chatService;
    private MatchDao matchDao;
    private GameEventListener eventListener;
    private Random random;
    private ArrayList<DeathEvent> eliminationQueue;
    private int nightDurationSeconds;
    private int discussionDurationSeconds;
    private int votingDurationSeconds;
    private int livingCountAtRoundStart;
    private int nextMatchId;
    private LocalDateTime matchStartedAt;

    public GameEngine() {
        this(null, null, null, 45, 60, 30);
    }

    public GameEngine(GameState state, ChatService chatService, MatchDao matchDao) {
        this(state, chatService, matchDao, 45, 60, 30);
    }

    public GameEngine(GameState state, ChatService chatService, MatchDao matchDao, int nightDurationSeconds, int discussionDurationSeconds, int votingDurationSeconds) {
        this.state = state;
        this.phaseTimer = new PhaseTimer();
        this.chatService = chatService;
        this.matchDao = matchDao;
        this.eventListener = null;
        this.random = new Random();
        this.eliminationQueue = new ArrayList<>();
        this.nightDurationSeconds = nightDurationSeconds;
        this.discussionDurationSeconds = discussionDurationSeconds;
        this.votingDurationSeconds = votingDurationSeconds;
        this.livingCountAtRoundStart = 0;
        this.nextMatchId = 0;
        this.matchStartedAt = null;
    }

    public synchronized void startMatch(Room room) {
        if (room == null) {
            return;
        }
        phaseTimer.stop();
        eliminationQueue.clear();
        this.matchStartedAt = LocalDateTime.now();

        state = new GameState(++nextMatchId, GamePhase.LOBBY, 0, 0, MatchOutcome.ONGOING, room.getPlayers());
        assignRandomRoles();
        advancePhase();
    }

    public synchronized void assignRandomRoles() {
        if (state == null) {
            return;
        }

        ArrayList<Player> players = state.getPlayers();
        int playerCount = players.size();
        if (playerCount == 0) {
            return;
        }

        ArrayList<Role> rolePool = new ArrayList<>();
        int werewolfCount = Math.max(1, playerCount / 4);
        for (int i = 0; i < werewolfCount && rolePool.size() < playerCount; i++) {
            rolePool.add(new WerewolfRole());
        }

        if (rolePool.size() < playerCount) {
            rolePool.add(new SeerRole());
        }
        if (rolePool.size() < playerCount) {
            rolePool.add(new GuardianRole());
        }
        if (rolePool.size() < playerCount) {
            rolePool.add(new HunterRole());
        }
        if (rolePool.size() < playerCount) {
            rolePool.add(new FramerRole());
        }

        while (rolePool.size() < playerCount) {
            rolePool.add(new VillagerRole());
        }

        for (int i = rolePool.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Role temp = rolePool.get(i);
            rolePool.set(i, rolePool.get(j));
            rolePool.set(j, temp);
        }

        for (int i = 0; i < playerCount; i++) {
            players.get(i).setRole(rolePool.get(i));
        }
    }

    public synchronized boolean submitNightAction(NightAction action) {
        if (state == null || action == null) {
            return false;
        }
        if (state.getGamePhase() != GamePhase.NIGHT) {
            return false;
        }
        if (!action.belongsToPhase(state.getPhaseId())) {
            return false;
        }

        int actorId = action.getActorId();
        int targetId = action.getTargetId();
        ActionType actionType = action.getActionType();

        Player actor = state.findPlayerById(actorId);
        Player target = state.findPlayerById(targetId);
        if (actor == null || target == null || !actor.isAlive() || !target.isAlive()) {
            return false;
        }

        Role role = actor.getRole();
        if (role == null || role.getNightAction() != actionType || actionType == ActionType.NONE) {
            return false;
        }
        if (actorId == targetId && !role.canTargetSelf()) {
            return false;
        }

        NightState night = state.getNightState();
        if (!role.executeNightAction(night, action, target)) {
            return false;
        }

        night.addAction(action);
        return true;
    }

    public synchronized boolean submitDayVote(VoteRecord vote) {
        if (state == null || vote == null) {
            return false;
        }
        if (state.getGamePhase() != GamePhase.DAY_VOTING) {
            return false;
        }

        Player voter = state.findPlayerById(vote.getVoterId());
        Player target = state.findPlayerById(vote.getTargetId());
        if (voter == null || target == null || !voter.isAlive() || !target.isAlive()) {
            return false;
        }

        return state.getDayVotingState().castVote(vote.getVoterId(), vote.getTargetId());
    }

    public synchronized void resolveNight() {
        if (state == null) {
            return;
        }

        phaseTimer.stop();
        NightState night = state.getNightState();
        if (night.getGuardianTargetId() != -1) {
            night.setProtectionActive(true);
        }

        for (NightAction action : night.getActions()) {
            if (action.getActionType() == ActionType.INSPECT) {
                boolean isWerewolf = resolveSeerInspection(action.getActorId(), action.getTargetId());
                String verdict = isWerewolf ? "WEREWOLF" : "NOT_WEREWOLF";
                notifyPrivateNotice(action.getActorId(), "Target " + action.getTargetId() + " terdeteksi " + verdict);
            }
        }

        ArrayList<DeathEvent> resolvedEvents = new ArrayList<>();
        int werewolfTargetId = night.resolveWerewolfTarget();
        if (werewolfTargetId != -1) {
            eliminationQueue.add(new DeathEvent(werewolfTargetId, DeathCause.WEREWOLF_ATTACK));
            resolvedEvents = processEliminations();
        }

        night.setProtectionActive(false);

        for (Player player : state.getPlayers()) {
            if (player.getRole() != null) {
                player.getRole().onNightEnd();
            }
        }

        notifyEliminationsResolved(GamePhase.DAWN, resolvedEvents);
    }

    public synchronized void resolveDayVoting() {
        if (state == null) {
            return;
        }

        phaseTimer.stop();
        DayVotingState dayVoting = state.getDayVotingState();
        int livingCount = state.getLivingPlayers().size();
        int validVotes = dayVoting.getValidVoteCount();
        int electedTargetId = dayVoting.resolveVote();

        ArrayList<DeathEvent> resolvedEvents = new ArrayList<>();
        if (electedTargetId != -1) {
            int topVotes = dayVoting.countVotesFor(electedTargetId);
            boolean quorumMet = (2 * validVotes >= livingCount);
            boolean concentrationMet = (2 * topVotes > validVotes);

            if (quorumMet && concentrationMet) {
                eliminationQueue.add(new DeathEvent(electedTargetId, DeathCause.DAY_EXECUTION));
                resolvedEvents = processEliminations();
            }
        }

        int livingCountAtRoundEnd = state.getLivingPlayers().size();
        if (livingCountAtRoundEnd == livingCountAtRoundStart) {
            state.setConsecutiveFullRoundsWithoutDeath(
                state.getConsecutiveFullRoundsWithoutDeath() + 1
            );
        } else {
            state.setConsecutiveFullRoundsWithoutDeath(0);
        }

        notifyEliminationsResolved(GamePhase.DAY_VOTING, resolvedEvents);
    }

    public synchronized ArrayList<DeathEvent> processEliminations() {
        ArrayList<DeathEvent> resolvedEvents = new ArrayList<>();
        if (state == null) {
            return resolvedEvents;
        }

        NightState night = state.getNightState();

        while (!eliminationQueue.isEmpty()) {
            DeathEvent event = eliminationQueue.remove(0);
            Player target = state.findPlayerById(event.getTargetId());

            if (target == null || !target.isAlive()) {
                continue;
            }

            if (event.isBlockable() && night.isProtectionActive() && night.getGuardianTargetId() == event.getTargetId()) {
                event.setBlocked(true);
                resolvedEvents.add(event);
                continue;
            }

            target.eliminate();
            resolvedEvents.add(event);

            if (target.getRole() != null) {
                int triggeredTargetId = target.getRole().onEliminated();
                if (triggeredTargetId != -1) {
                    eliminationQueue.add(new DeathEvent(triggeredTargetId, DeathCause.HUNTER_TRIGGER));
                }
            }
        }

        return resolvedEvents;
    }

    public synchronized MatchOutcome checkWinCondition() {
        if (state == null) {
            return MatchOutcome.ONGOING;
        }

        int livingWerewolves = 0;
        int livingVillains = 0;
        int livingHeroes = 0;

        for (Player player : state.getLivingPlayers()) {
            Role role = player.getRole();
            if (role == null) {
                continue;
            }
            if (role.getRoleType() == RoleType.WEREWOLF) {
                livingWerewolves++;
            }
            if (role.getFaction() == Faction.VILLAIN) {
                livingVillains++;
            } else if (role.getFaction() == Faction.HERO) {
                livingHeroes++;
            }
        }

        if (livingWerewolves == 0) {
            return MatchOutcome.HERO_WIN;
        }
        if (livingVillains >= livingHeroes) {
            return MatchOutcome.VILLAIN_WIN;
        }
        if (state.getConsecutiveFullRoundsWithoutDeath() >= 3) {
            return MatchOutcome.DRAW;
        }
        return MatchOutcome.ONGOING;
    }

    public synchronized void advancePhase() {
        if (state == null || state.isFinished()) {
            return;
        }

        GamePhase current = state.getGamePhase();

        if (current == GamePhase.LOBBY) {
            startNextNight();
        } else if (current == GamePhase.NIGHT) {
            state.changePhase(GamePhase.DAWN);
            notifyPhaseChanged(GamePhase.DAWN, state.getRoundNumber(), state.getPhaseId(), 0);
            resolveNight();

            MatchOutcome outcome = checkWinCondition();
            if (outcome != MatchOutcome.ONGOING) {
                finishMatch(outcome);
                return;
            }

            state.changePhase(GamePhase.DAY_DISCUSSION);
            notifyPhaseChanged(GamePhase.DAY_DISCUSSION, state.getRoundNumber(), state.getPhaseId(), discussionDurationSeconds);
            phaseTimer.start(discussionDurationSeconds, () -> advancePhase());
        } else if (current == GamePhase.DAY_DISCUSSION) {
            state.getDayVotingState().reset();
            state.changePhase(GamePhase.DAY_VOTING);
            notifyPhaseChanged(GamePhase.DAY_VOTING, state.getRoundNumber(), state.getPhaseId(), votingDurationSeconds);
            phaseTimer.start(votingDurationSeconds, () -> advancePhase());
        } else if (current == GamePhase.DAY_VOTING) {
            resolveDayVoting();

            MatchOutcome outcome = checkWinCondition();
            if (outcome != MatchOutcome.ONGOING) {
                finishMatch(outcome);
                return;
            }

            startNextNight();
        }
    }

    public synchronized boolean resolveSeerInspection(int seerId, int targetId) {
        if (state == null) {
            return false;
        }

        Player seer = state.findPlayerById(seerId);
        Player target = state.findPlayerById(targetId);
        if (seer == null || seer.getRole() == null) {
            return false;
        }

        return seer.getRole().inspect(target, state.getNightState().getFramerTargetId());
    }

    public synchronized void finishMatch(MatchOutcome outcome) {
        phaseTimer.stop();
        if (state != null) {
            state.setOutcome(outcome);
            state.changePhase(GamePhase.FINISHED);
            Faction winner = (outcome == MatchOutcome.HERO_WIN)
                ? Faction.HERO
                : (outcome == MatchOutcome.VILLAIN_WIN ? Faction.VILLAIN : null);
            MatchResult result = new MatchResult(
                state.getMatchId(),
                winner,
                outcome,
                matchStartedAt,
                LocalDateTime.now(),
                state.getRoundNumber()
            );
            notifyMatchFinished(result);
        }
    }

    private void startNextNight() {
        state.setRoundNumber(state.getRoundNumber() + 1);
        state.getNightState().resetForNextNight();
        livingCountAtRoundStart = state.getLivingPlayers().size();
        state.changePhase(GamePhase.NIGHT);
        notifyPhaseChanged(GamePhase.NIGHT, state.getRoundNumber(), state.getPhaseId(), nightDurationSeconds);
        phaseTimer.start(nightDurationSeconds, () -> advancePhase());
    }

    private void notifyPhaseChanged(GamePhase phase, int roundNumber, int phaseId, int durationSeconds) {
        if (eventListener != null) {
            eventListener.onPhaseChanged(phase, roundNumber, phaseId, durationSeconds);
        }
    }

    private void notifyEliminationsResolved(GamePhase phase, ArrayList<DeathEvent> events) {
        if (eventListener != null) {
            eventListener.onEliminationsResolved(phase, events);
        }
    }

    private void notifyPrivateNotice(int playerId, String message) {
        if (eventListener != null) {
            eventListener.onPrivateNotice(playerId, message);
        }
    }

    private void notifyMatchFinished(MatchResult result) {
        if (eventListener != null) {
            eventListener.onMatchFinished(result);
        }
    }

    public synchronized void setEventListener(GameEventListener eventListener) {
        this.eventListener = eventListener;
    }

    public GameEventListener getEventListener() { return eventListener; }

    public GameState getState() { return state; }

    public PhaseTimer getPhaseTimer() { return phaseTimer; }

    public ChatService getChatService() { return chatService; }

    public MatchDao getMatchDao() { return matchDao; }
}
