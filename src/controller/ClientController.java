// TIO

package controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;
import model.Room;
import model.PlayerProfile;
import model.enums.AccountStatus;
import model.enums.ActionType;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import network.GameClient;
import network.GameClientListener;
import network.MessageType;
import network.NetworkMessage;
import view.PlayerViewData;
import view.page.GamePanel;
import view.page.LobbyPanel;


public class ClientController implements GameClientListener {

    private final GameClient client;
    private final ExecutorService sendExecutor;
    private final ClientSession session;

    private LobbyPanel lobbyPanel;
    private GamePanel gamePanel;
    private int nextRequestId;
    private volatile int localAvatarIndex = 1;
    private IntConsumer onAvatarUpdated;

    private Runnable onMatchStarted;
    private Runnable onReturnToLobby;
    private Runnable onRoomExited;
    private Runnable onDisconnectedToLogin;
    private AuthListener authListener;
    private final Map<Integer, ProfileCallback> profileCallbacks = new HashMap<>();
    private final Map<Integer, AvatarUpdateCallback> avatarCallbacks = new HashMap<>();

    public interface ProfileCallback {
        void onSuccess(PlayerProfile profile);
        void onFailure(String message);
    }

    public interface AvatarUpdateCallback {
        void onComplete(boolean success, int avatarIndex, String message);
    }

    public interface AuthListener {
        void onAuthSuccess(int playerId, String username);
        void onAuthFailure(String reason);
    }

    public ClientController() {
        this(new GameClient());
    }

    public ClientController(GameClient client) {
        if (client == null) {
            throw new IllegalArgumentException("GameClient tidak boleh null.");
        }
        this.client = client;
        this.session = new ClientSession();
        this.client.setListener(this);
        this.sendExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "werewolf-client-sender");
            t.setDaemon(true);
            return t;
        });
    }

    // ---------- Koneksi ----------

    public void connect(String host, int port) throws IOException {
        client.connect(host, port);
        String address = host + ":" + port;
        session.setConnectedAddress(address);
        SwingUtilities.invokeLater(() -> {
            if (lobbyPanel != null) {
                lobbyPanel.setServerAddress(address);
            }
        });
    }

    public void connectToServer(String host, int port) throws IOException {
        connect(host, port);
    }

    public void disconnect() {
        client.disconnect();
        runOnEdt(() -> {
            session.resetAll();
            if (lobbyPanel != null) {
                lobbyPanel.clearRoom();
            }
            if (gamePanel != null) {
                gamePanel.stopTimers();
            }
        });
    }

    public boolean isConnected() {
        return client.isConnected();
    }

    public String getConnectedAddress() {
        return session.getConnectedAddress();
    }

    // ---------- Autentikasi ----------

    public void login(String username, String password) {
        send(MessageType.AUTH_LOGIN, 0, 0, username, password);
    }

    public void register(String username, String password, String displayName) {
        send(MessageType.AUTH_REGISTER, 0, 0, username, password, displayName);
    }

    // ---------- Room ----------

    public void createRoom() {
        send(MessageType.CREATE_ROOM, 0, 0);
    }

    public void joinRoom(String roomCode) {
        send(MessageType.JOIN_ROOM, 0, 0, roomCode);
    }

    public void leaveRoom() {
        send(MessageType.LEAVE_ROOM, 0, 0);
    }

    public void removePlayer(int targetPlayerId) {
        send(MessageType.REMOVE_PLAYER, 0, 0, String.valueOf(targetPlayerId));
    }

    public void removePlayers(ArrayList<Integer> targetPlayerIds) {
        if (targetPlayerIds == null) {
            return;
        }
        for (Integer targetId : targetPlayerIds) {
            if (targetId != null && targetId > 0 && targetId != getPlayerId()) {
                removePlayer(targetId);
            }
        }
    }

    public void startMatch() {
        send(MessageType.START_MATCH, 0, 0);
    }

    public void returnToLobby() {
        session.resetMatchState();
        if (gamePanel != null) {
            gamePanel.stopTimers();
        }
        if ("CLOSED".equals(session.getRoomStatus())) {
            session.resetRoom();
            if (lobbyPanel != null) {
                lobbyPanel.clearRoom();
                lobbyPanel.showStatus("Room telah ditutup karena Host terputus.");
            }
        }
        if (onReturnToLobby != null) {
            onReturnToLobby.run();
        }
    }

    // ---------- Aksi pertandingan ----------

    public boolean submitNightAction(int targetId) {
        ActionType actionType = session.getLocalNightActionType();
        if (!session.canSubmitNightActionNow()) {
            return false;
        }
        session.setNightActionPending(true);
        send(
            MessageType.NIGHT_ACTION,
            session.getCurrentMatchId(),
            session.getCurrentPhaseId(),
            actionType.name(),
            String.valueOf(targetId)
        );
        return true;
    }

    public void submitNightAction(ActionType actionType, int targetId) {
        if (actionType == null || !session.canSubmitNightActionNow()) {
            return;
        }
        session.setNightActionPending(true);
        send(
            MessageType.NIGHT_ACTION,
            session.getCurrentMatchId(),
            session.getCurrentPhaseId(),
            actionType.name(),
            String.valueOf(targetId)
        );
    }

    public boolean submitDayVote(int targetId) {
        if (!session.canSubmitDayVoteNow()) {
            return false;
        }
        session.setDayVotePending(true);
        send(
            MessageType.DAY_VOTE,
            session.getCurrentMatchId(),
            session.getCurrentPhaseId(),
            String.valueOf(targetId)
        );
        return true;
    }

    public void sendChat(ChatChannel channel, String content) {
        if (channel == null || content == null || content.trim().isEmpty()) {
            return;
        }
        send(
            MessageType.CHAT_SEND,
            session.getCurrentMatchId(),
            session.getCurrentPhaseId(),
            channel.name(),
            content.trim()
        );
    }

    public void sendLobbyChat(String content) {
        if (content == null || content.trim().isEmpty()) {
            return;
        }
        send(MessageType.CHAT_SEND, 0, 0, ChatChannel.LOBBY.name(), content.trim());
    }

    public void requestPlayerProfile(int targetPlayerId, ProfileCallback callback) {
        int requestId = nextRequestId();
        if (callback != null) {
            synchronized (profileCallbacks) {
                profileCallbacks.put(requestId, callback);
            }
        }
        sendWithRequestId(
            MessageType.PROFILE_REQUEST,
            0,
            0,
            requestId,
            String.valueOf(Math.max(0, targetPlayerId))
        );
    }

    public void updateAvatarIndex(int avatarIndex, AvatarUpdateCallback callback) {
        if (avatarIndex < 1 || avatarIndex > 12) {
            if (callback != null) {
                callback.onComplete(false, avatarIndex, "Nomor avatar harus 1 sampai 12.");
            }
            return;
        }

        int requestId = nextRequestId();
        if (callback != null) {
            synchronized (avatarCallbacks) {
                avatarCallbacks.put(requestId, callback);
            }
        }
        sendWithRequestId(
            MessageType.PROFILE_AVATAR_UPDATE,
            0,
            0,
            requestId,
            String.valueOf(avatarIndex)
        );
    }

    private int nextRequestId() {
        synchronized (this) {
            return ++nextRequestId;
        }
    }

    private void send(MessageType type, int matchId, int phaseId, String... fields) {
        int requestId = nextRequestId();
        sendWithRequestId(type, matchId, phaseId, requestId, fields);
    }

    private void sendWithRequestId(
            MessageType type,
            int matchId,
            int phaseId,
            int requestId,
            String... fields
    ) {
        NetworkMessage message = new NetworkMessage(type, matchId, phaseId, requestId, fields);

        sendExecutor.submit(() -> {
            try {
                client.send(message);
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    clearPendingActions();
                    deliverRequestFailure(requestId, "Tidak dapat mengirim pesan: " + e.getMessage());
                    showConnectionError("Tidak dapat mengirim pesan: " + e.getMessage());
                });
            }
        });
    }

    private void deliverRequestFailure(int requestId, String reason) {
        ProfileCallback profileCallback;
        synchronized (profileCallbacks) {
            profileCallback = profileCallbacks.remove(requestId);
        }
        if (profileCallback != null) {
            profileCallback.onFailure(reason);
        }

        AvatarUpdateCallback avatarCallback;
        synchronized (avatarCallbacks) {
            avatarCallback = avatarCallbacks.remove(requestId);
        }
        if (avatarCallback != null) {
            avatarCallback.onComplete(false, -1, reason);
        }
    }

    // ---------- Registrasi View ----------

    public void setLobbyPanel(LobbyPanel lobbyPanel) {
        this.lobbyPanel = lobbyPanel;
        if (lobbyPanel != null) {
            lobbyPanel.setLocalPlayerId(session.getPlayerId());
            if (!session.getConnectedAddress().isEmpty()) {
                lobbyPanel.setServerAddress(session.getConnectedAddress());
            }
        }
    }

    public void setGamePanel(GamePanel gamePanel) {
        this.gamePanel = gamePanel;
    }

    /**
     * MainFrame milik Anggota 1 dapat memasang callback untuk berpindah
     * dari LobbyPanel ke GamePanel ketika Host mengirim PHASE_CHANGED.
     */
    public void setOnMatchStarted(Runnable onMatchStarted) {
        this.onMatchStarted = onMatchStarted;
    }

    public void setOnReturnToLobby(Runnable onReturnToLobby) {
        this.onReturnToLobby = onReturnToLobby;
    }

    public void setOnRoomExited(Runnable onRoomExited) {
        this.onRoomExited = onRoomExited;
    }

    public void setOnDisconnectedToLogin(Runnable onDisconnectedToLogin) {
        this.onDisconnectedToLogin = onDisconnectedToLogin;
    }

    public void setAuthListener(AuthListener authListener) {
        this.authListener = authListener;
    }

    public void setOnAvatarUpdated(IntConsumer onAvatarUpdated) {
        this.onAvatarUpdated = onAvatarUpdated;
    }

    public int getLocalAvatarIndex() {
        return localAvatarIndex;
    }

    // ---------- Callback GameClient ----------

    @Override
    public void onMessage(NetworkMessage message) {
        SwingUtilities.invokeLater(() -> handleMessageOnEDT(message));
    }

    private void handleMessageOnEDT(NetworkMessage message) {
        if (message == null) {
            return;
        }

        switch (message.getType()) {
            case AUTH_OK:
                handleAuthOk(message);
                break;
            case AUTH_FAILED:
                if (authListener != null) {
                    authListener.onAuthFailure(message.getField(0));
                } else {
                    showConnectionError(message.getField(0));
                }
                break;
            case ERROR:
                clearPendingActions();
                deliverRequestFailure(message.getRequestId(), message.getField(0));
                showConnectionError(message.getField(0));
                break;
            case PROFILE_RESPONSE:
                handleProfileResponse(message);
                break;
            case PROFILE_AVATAR_UPDATED:
                handleAvatarUpdated(message);
                break;
            case ROOM_CREATED:
            case ROOM_JOINED:
                handleRoomEntered(message);
                break;
            case ROOM_UPDATED:
                handleRoomUpdated(message);
                break;
            case PLAYER_INFO:
                handlePlayerInfo(message);
                break;
            case PLAYER_REMOVED:
            case ROOM_LEFT:
            case ROOM_CLOSED:
                handleRoomExited(message.getField(0));
                break;
            case PHASE_CHANGED:
                handlePhaseChanged(message);
                break;
            case ROLE_ASSIGNED:
                session.setLocalRole(message.getField(0));
                session.setLocalFaction(message.getField(1));
                if (gamePanel != null) {
                    gamePanel.refreshRoleAndControls();
                }
                break;
            case ACTION_RESULT:
                handleActionResult(Boolean.parseBoolean(message.getField(0)), message.getField(1));
                break;
            case VOTE_RESULT:
                handleVoteResult(Boolean.parseBoolean(message.getField(0)), message.getField(1));
                break;
            case VOTE_UPDATE:
                handleVoteUpdate(message);
                break;
            case CHAT_MESSAGE:
                handleChatMessage(message);
                break;
            case PRIVATE_NOTICE:
                if (gamePanel != null) {
                    String targetName = message.getField(1);
                    String roleCode = message.getField(2);
                    if (targetName != null && !targetName.isEmpty() && roleCode != null && !roleCode.isEmpty()) {
                        gamePanel.showSeerInspection(targetName, roleCode);
                    } else {
                        gamePanel.showPrivateNotice(message.getField(0));
                    }
                }
                break;
            case PLAYER_ELIMINATED:
                handlePlayerEliminated(message);
                break;
            case ROLE_REVEAL:
                if (gamePanel != null) {
                    gamePanel.addFinalRole(
                        parseInt(message.getField(0), -1),
                        message.getField(1),
                        message.getField(2),
                        message.getField(3)
                    );
                }
                break;
            case MATCH_FINISHED:
                session.setCurrentPhase(GamePhase.FINISHED);
                if (gamePanel != null) {
                    gamePanel.showMatchResult(message.getField(0), message.getField(1));
                }
                break;
            default:
                break;
        }
    }

    private void handleAuthOk(NetworkMessage message) {
        int id = parseInt(message.getField(0), -1);
        String name = message.getField(1);
        localAvatarIndex = parseInt(message.getField(2), 1);
        if (localAvatarIndex < 1 || localAvatarIndex > 12) {
            localAvatarIndex = 1;
        }
        session.setPlayerId(id);
        session.setUsername(name);
        if (lobbyPanel != null) {
            lobbyPanel.setLocalPlayerId(id);
        }
        if (gamePanel != null) {
            gamePanel.setLocalPlayerId(id);
        }
        if (authListener != null) {
            authListener.onAuthSuccess(id, session.getUsername());
        }
    }

    private void handleRoomEntered(NetworkMessage message) {
        session.setRoomCode(message.getField(0));
        session.setRoomStatus(message.getField(1) == null ? "WAITING" : message.getField(1));
        session.setMaxPlayers(parseInt(message.getField(2), Room.MAX_PLAYERS));
        if (lobbyPanel != null) {
            lobbyPanel.setRoomInfo(
                session.getRoomCode(),
                session.getRoomStatus(),
                Math.max(1, session.getPlayerCount()),
                session.getMaxPlayers()
            );
            lobbyPanel.showStatus(
                message.getType() == MessageType.ROOM_CREATED
                    ? "Room berhasil dibuat. Bagikan kode kepada teman."
                    : "Berhasil bergabung ke room."
            );
        }
    }

    private void handleRoomUpdated(NetworkMessage message) {
        session.setRoomCode(message.getField(0));
        session.setRoomStatus(message.getField(1));
        int count = parseInt(message.getField(2), 0);
        session.setMaxPlayers(parseInt(message.getField(3), Room.MAX_PLAYERS));
        session.clearPlayersForSnapshot();

        if (lobbyPanel != null) {
            lobbyPanel.beginPlayerSnapshot();
            lobbyPanel.setRoomInfo(session.getRoomCode(), session.getRoomStatus(), count, session.getMaxPlayers());
        }
        if (gamePanel != null) {
            gamePanel.beginPlayerSnapshot();
        }
    }

    private void handlePlayerInfo(NetworkMessage message) {
        int id = parseInt(message.getField(0), -1);
        boolean alive = Boolean.parseBoolean(message.getField(3));
        boolean host = Boolean.parseBoolean(message.getField(4));
        String role = message.getField(5);
        int avatarIndex = parseInt(message.getField(6), Math.floorMod(id - 1, 12) + 1);
        String username = message.getField(7);

        session.upsertPlayer(new PlayerViewData(
            id,
            message.getField(1),
            username,
            message.getField(2),
            alive,
            host,
            role,
            avatarIndex
        ));

        if (id == session.getPlayerId()) {
            session.setLocalHost(host);
            session.setLocalAlive(alive);
            if (role != null && !"UNKNOWN".equals(role) && !"UNASSIGNED".equals(role)) {
                session.setLocalRole(role);
            }
            if (!alive && session.isInGame() && !session.isEliminatedNotified()) {
                markLocalEliminated();
            }
        }

        ArrayList<PlayerViewData> snapshot = session.copyPlayers();
        if (lobbyPanel != null) {
            lobbyPanel.refreshPlayers(snapshot);
        }
        if (gamePanel != null) {
            gamePanel.refreshPlayers(snapshot);
        }
    }

    private void handleProfileResponse(NetworkMessage message) {
        int requestId = message.getRequestId();
        ProfileCallback callback;
        synchronized (profileCallbacks) {
            callback = profileCallbacks.remove(requestId);
        }
        if (callback == null) {
            return;
        }

        try {
            PlayerProfile profile = new PlayerProfile(
                parseInt(message.getField(0), -1),
                message.getField(1),
                message.getField(2),
                AccountStatus.valueOf(message.getField(3)),
                parseInt(message.getField(4), 1),
                parseInt(message.getField(5), 0),
                parseInt(message.getField(6), 0),
                parseInt(message.getField(7), 0),
                parseInt(message.getField(8), 0),
                parseInt(message.getField(9), 0),
                parseInt(message.getField(10), 0),
                message.getField(11),
                parseInt(message.getField(12), 0)
            );
            callback.onSuccess(profile);
        } catch (Exception e) {
            callback.onFailure("Data profil dari server tidak dapat dibaca.");
        }
    }

    private void handleAvatarUpdated(NetworkMessage message) {
        int requestId = message.getRequestId();
        AvatarUpdateCallback callback;
        synchronized (avatarCallbacks) {
            callback = avatarCallbacks.remove(requestId);
        }
        boolean success = Boolean.parseBoolean(message.getField(0));
        int avatarIndex = parseInt(message.getField(1), -1);
        String status = message.getField(2);
        if (success && avatarIndex >= 1 && avatarIndex <= 12) {
            localAvatarIndex = avatarIndex;
            if (onAvatarUpdated != null) {
                onAvatarUpdated.accept(avatarIndex);
            }
        }
        if (callback != null) {
            callback.onComplete(success, avatarIndex, status);
        }
    }

    private void handleRoomExited(String reason) {
        session.resetRoom();
        if (lobbyPanel != null) {
            lobbyPanel.clearRoom();
            lobbyPanel.showStatus(reason);
        }
        if (gamePanel != null) {
            gamePanel.stopTimers();
        }
        if (onRoomExited != null) {
            onRoomExited.run();
        }
    }

    private void handlePhaseChanged(NetworkMessage message) {
        String phaseName = message.getField(0);
        int round = parseInt(message.getField(1), 0);
        int duration = parseInt(message.getField(2), 0);

        GamePhase next;
        try {
            next = GamePhase.valueOf(phaseName);
        } catch (Exception ex) {
            showConnectionError("Fase permainan tidak dikenali: " + phaseName);
            return;
        }

        boolean isNewMatch = next == GamePhase.NIGHT
            && (!session.isInGame() || message.getMatchId() != session.getCurrentMatchId());

        session.setCurrentMatchId(message.getMatchId());
        session.setCurrentPhaseId(message.getPhaseId());

        if (isNewMatch) {
            session.prepareForNewMatch();
            if (gamePanel != null) {
                gamePanel.resetForNewMatch();
            }
            if (onMatchStarted != null) {
                onMatchStarted.run();
            }
        }

        GamePhase oldPhase = session.getCurrentPhase();
        session.onPhaseEntered(next, round);
        if (gamePanel != null) {
            gamePanel.updatePhase(oldPhase, next, round, duration);
        }
    }

    private void handleActionResult(boolean accepted, String message) {
        session.setNightActionPending(false);
        if (accepted && session.locksAfterFirstNightAction()) {
            session.setNightActionLocked(true);
        }
        if (gamePanel != null) {
            gamePanel.updateActionResult(accepted, message);
        }
    }

    private void handleVoteResult(boolean accepted, String message) {
        session.setDayVotePending(false);
        String displayMessage = accepted ? session.recordVoteAccepted() : message;
        if (gamePanel != null) {
            gamePanel.updateVoteResult(accepted, displayMessage);
        }
    }

    private void handleVoteUpdate(NetworkMessage message) {
        if (message.getMatchId() != session.getCurrentMatchId()
                || message.getPhaseId() != session.getCurrentPhaseId()) {
            return;
        }
        Map<Integer, Integer> voterToTarget = new LinkedHashMap<>();
        Set<Integer> lockedVoters = new HashSet<>();
        String[] fields = message.getFields();
        if (fields != null) {
            for (String entry : fields) {
                if (entry == null || entry.isEmpty()) {
                    continue;
                }
                String[] parts = entry.split(",", -1);
                if (parts.length < 2) {
                    continue;
                }
                int voterId = parseInt(parts[0], -1);
                int targetId = parseInt(parts[1], -1);
                boolean locked = parts.length >= 3 && Boolean.parseBoolean(parts[2]);
                if (voterId > 0 && targetId > 0) {
                    voterToTarget.put(voterId, targetId);
                    if (locked) {
                        lockedVoters.add(voterId);
                    }
                }
            }
        }
        if (gamePanel != null) {
            gamePanel.updateDayVotes(voterToTarget, lockedVoters);
        }
    }

    private void handleChatMessage(NetworkMessage message) {
        // Format server: id, senderName, channel, content, sentAt.
        String sender = message.getField(1);
        ChatChannel channel;
        try {
            channel = ChatChannel.valueOf(message.getField(2));
        } catch (Exception ex) {
            return;
        }
        String content = message.getField(3);

        if (gamePanel != null) {
            gamePanel.appendChatMessage(channel, sender, content);
        }
        if (lobbyPanel != null) {
            if (channel == ChatChannel.SYSTEM_LOG) {
                lobbyPanel.appendSystemLog(content);
            } else if (channel == ChatChannel.LOBBY) {
                lobbyPanel.appendLobbyChat(sender, content, false);
            }
        }
    }

    private void handlePlayerEliminated(NetworkMessage message) {
        int id = parseInt(message.getField(0), -1);
        String cause = message.getField(1);
        boolean blocked = Boolean.parseBoolean(message.getField(2));
        String role = message.getField(3);

        if (!blocked) {
            PlayerViewData target = session.findPlayerById(id);
            if (target != null) {
                target.setAlive(false);
                target.setRole(role);
            }
            if (id == session.getPlayerId()) {
                markLocalEliminated();
            }
        }
        if (gamePanel != null) {
            gamePanel.showElimination(id, cause, blocked, role);
        }
    }

    private void markLocalEliminated() {
        session.markLocalEliminated();
        if (gamePanel != null) {
            gamePanel.onLocalEliminated();
        }
    }

    private void clearPendingActions() {
        session.clearPendingActions();
        if (gamePanel != null) {
            gamePanel.refreshControls();
        }
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            session.resetAll();
            if (lobbyPanel != null) {
                lobbyPanel.clearRoom();
                lobbyPanel.showStatus(reason);
            }
            if (gamePanel != null) {
                gamePanel.stopTimers();
                gamePanel.showStatus(reason);
            }
            if (onDisconnectedToLogin != null) {
                onDisconnectedToLogin.run();
            }
            if (authListener != null) {
                authListener.onAuthFailure(reason);
            }
        });
    }

    private static void runOnEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }

    private void showConnectionError(String message) {
        String safeMessage = message == null ? "Terjadi kesalahan." : message;
        if (session.getPlayerId() < 0 && authListener != null) {
            authListener.onAuthFailure(safeMessage);
            return;
        }
        if (session.isInGame() && gamePanel != null) {
            gamePanel.showStatus(safeMessage);
        } else if (lobbyPanel != null) {
            lobbyPanel.showStatus(safeMessage);
        } else if (gamePanel != null) {
            gamePanel.showStatus(safeMessage);
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    // ---------- Query View ke ClientSession ----------

    public boolean canStartMatch() { return session.canStartMatch(); }
    public boolean isValidRoomCode(String code) { return session.isValidRoomCode(code); }
    public ActionType getLocalNightActionType() { return session.getLocalNightActionType(); }
    public boolean canTargetAtNight(PlayerViewData target) { return session.canTargetAtNight(target); }
    public boolean needsNightActionConfirmation() { return session.needsNightActionConfirmation(); }
    public boolean canWriteChat(ChatChannel channel) { return session.canWriteChat(channel); }
    public boolean canAccessWerewolfChat() { return session.canAccessWerewolfChat(); }
    public boolean canAccessGhostChat() { return session.canAccessGhostChat(); }
    public boolean canSubmitNightActionNow() { return session.canSubmitNightActionNow(); }
    public boolean canSubmitDayVoteNow() { return session.canSubmitDayVoteNow(); }
    public boolean hasDayVote() { return session.hasDayVote(); }
    public String getRoleInstruction() { return session.getRoleInstruction(); }
    public String getRoleDescription() { return session.getRoleDescription(); }
    public String displayRoleName(String role) { return session.displayRoleName(role); }
    public String displayPhaseName(GamePhase phase) { return session.displayPhaseName(phase); }
    public ArrayList<PlayerViewData> getPlayers() { return session.copyPlayers(); }
    public PlayerViewData findPlayerById(int id) { return session.findPlayerById(id); }

    public int getPlayerId() { return session.getPlayerId(); }
    public String getUsername() { return session.getUsername(); }
    public String getLocalRole() { return session.getLocalRole(); }
    public String getLocalFaction() { return session.getLocalFaction(); }
    public boolean isLocalAlive() { return session.isLocalAlive(); }
    public boolean isLocalHost() { return session.isLocalHost(); }
    public GamePhase getCurrentPhase() { return session.getCurrentPhase(); }
    public int getCurrentRound() { return session.getCurrentRound(); }
    public String getRoomCode() { return session.getRoomCode(); }
    public String getRoomStatus() { return session.getRoomStatus(); }
    public int getMaxPlayers() { return session.getMaxPlayers(); }
    public GameClient getGameClient() { return client; }
}
