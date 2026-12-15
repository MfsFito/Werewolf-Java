// TIO

package network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

import model.ChatMessage;
import model.DeathEvent;
import model.GameState;
import model.MatchResult;
import model.NightAction;
import model.Player;
import model.PlayerAccount;
import model.Room;
import model.VoteRecord;

import model.enums.ActionType;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import model.enums.MatchOutcome;
import model.enums.VoteType;

import model.roles.Role;

import service.AccountService;
import service.ChatService;
import service.GameEngine;
import service.GameEventListener;
import service.RoomService;

public class GameServer implements GameEventListener {

    public static final int DEFAULT_PORT = 5000;

    private final AccountService accountService;
    private final RoomService roomService;
    private final GameEngine gameEngine;
    private final ChatService chatService;

    private final ArrayList<ClientHandler> clients;

    private ServerSocket serverSocket;
    private Thread acceptThread;

    private volatile boolean running;

    private int nextPlayerId;

    public GameServer(
            AccountService accountService,
            RoomService roomService,
            GameEngine gameEngine
    ) {
        if (accountService == null || roomService == null || gameEngine == null) {
            throw new IllegalArgumentException(
                "Service dan GameEngine tidak boleh null."
            );
        }

        this.accountService = accountService;
        this.roomService = roomService;
        this.gameEngine = gameEngine;

        ChatService existingChatService = gameEngine.getChatService();

        this.chatService = existingChatService != null
                ? existingChatService
                : new ChatService();

        this.clients = new ArrayList<>();

        this.running = false;
        this.nextPlayerId = 0;

        // Server menerima event dari GameEngine.
        this.gameEngine.setEventListener(this);
    }

    public synchronized void startServer() throws IOException {
        startServer(DEFAULT_PORT);
    }

    public synchronized void startServer(int port) throws IOException {
        if (running) {
            return;
        }

        serverSocket = new ServerSocket(port);
        running = true;

        acceptThread = new Thread(
            this::acceptConnections,
            "werewolf-server-accept"
        );

        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptConnections() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();

                ClientHandler handler = new ClientHandler(this, socket);

                synchronized (clients) {
                    clients.add(handler);
                }

                handler.start();

            } catch (IOException e) {
                if (running) {
                    System.err.println(
                        "Gagal menerima koneksi: " + e.getMessage()
                    );
                }
            }
        }
    }

    public synchronized void stopServer() {
        running = false;

        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Gagal menutup server socket.");
        }

        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.closeConnection();
            }

            clients.clear();
        }
    }

    public boolean isRunning() {
        return running;
    }

    public void handleMessage(
            ClientHandler handler,
            NetworkMessage message
    ) {
        if (handler == null || message == null) {
            return;
        }

        MessageType type = message.getType();

        // Autentikasi adalah satu-satunya operasi sebelum login.
        if (type == MessageType.AUTH_LOGIN) {
            handleLogin(handler, message);
            return;
        }

        if (type == MessageType.AUTH_REGISTER) {
            handleRegister(handler, message);
            return;
        }

        Player player = handler.getPlayer();

        if (player == null) {
            sendError(handler, "Silakan login terlebih dahulu.");
            return;
        }

        try {
            switch (type) {

                case CREATE_ROOM:
                    handleCreateRoom(handler);
                    break;

                case JOIN_ROOM:
                    handleJoinRoom(handler, message);
                    break;

                case REMOVE_PLAYER:
                    handleRemovePlayer(handler, message);
                    break;

                case START_MATCH:
                    handleStartMatch(handler);
                    break;

                case NIGHT_ACTION:
                    handleNightAction(handler, message);
                    break;

                case DAY_VOTE:
                    handleDayVote(handler, message);
                    break;

                case CHAT_SEND:
                    handleChat(handler, message);
                    break;

                default:
                    sendError(handler, "Jenis permintaan tidak dikenal.");
                    break;
            }

        } catch (Exception e) {
            sendError(handler, "Permintaan gagal diproses.");
            System.err.println("Server error: " + e.getMessage());
        }
    }

    private void handleLogin(
            ClientHandler handler,
            NetworkMessage message
    ) {
        if (handler.isAuthenticated()) {
            sendError(handler, "Anda sudah login.");
            return;
        }

        String username = message.getField(0);
        String password = message.getField(1);

        if (username == null || password == null) {
            sendError(handler, "Data login tidak lengkap.");
            return;
        }

        // AccountService berasal dari pekerjaan Anggota 1.
        PlayerAccount account = accountService.authenticate(
            username,
            password
        );

        if (account == null) {
            handler.send(new NetworkMessage(
                MessageType.AUTH_FAILED,
                0, 0, message.getRequestId(),
                "Username atau password salah."
            ));

            return;
        }

        authenticatePlayer(handler, account, username, message.getRequestId());
    }

    private void handleRegister(
            ClientHandler handler,
            NetworkMessage message
    ) {
        if (handler.isAuthenticated()) {
            sendError(handler, "Anda sudah login.");
            return;
        }

        String username = message.getField(0);
        String password = message.getField(1);
        String displayName = message.getField(2);

        if (username == null || password == null || displayName == null) {
            sendError(handler, "Data registrasi tidak lengkap.");
            return;
        }

        PlayerAccount account = accountService.register(
            username,
            password,
            displayName
        );

        if (account == null) {
            handler.send(new NetworkMessage(
                MessageType.AUTH_FAILED,
                0, 0, message.getRequestId(),
                "Registrasi gagal. Periksa username."
            ));

            return;
        }

        authenticatePlayer(
            handler,
            account,
            displayName,
            message.getRequestId()
        );
    }

    private void authenticatePlayer(
            ClientHandler handler,
            PlayerAccount account,
            String displayName,
            int requestId
    ) {
        Player player;

        synchronized (this) {
            player = new Player(
                ++nextPlayerId,
                account,
                displayName,
                false
            );
        }

        handler.setPlayer(player);

        handler.send(new NetworkMessage(
            MessageType.AUTH_OK,
            0, 0, requestId,
            String.valueOf(player.getId()),
            player.getDisplayName()
        ));
    }

    private void handleCreateRoom(ClientHandler handler) {
        Player player = handler.getPlayer();

        Room room = roomService.createRoom(player);

        if (room == null) {
            sendError(handler, "Room tidak dapat dibuat.");
            return;
        }

        handler.send(new NetworkMessage(
            MessageType.ROOM_CREATED,
            0, 0, 0,
            room.getRoomCode(),
            room.getStatus().name()
        ));

        addSystemLog(room, player.getDisplayName() + " membuat room.");

        sendRoomSnapshot(room);
    }

    private void handleJoinRoom(
            ClientHandler handler,
            NetworkMessage message
    ) {
        Player player = handler.getPlayer();

        String roomCode = message.getField(0);

        Room room = roomService.joinRoom(roomCode, player);

        if (room == null) {
            sendError(handler, "Room tidak ditemukan atau sudah penuh.");
            return;
        }

        handler.send(new NetworkMessage(
            MessageType.ROOM_JOINED,
            0, 0, message.getRequestId(),
            room.getRoomCode(),
            room.getStatus().name()
        ));

        addSystemLog(
            room,
            player.getDisplayName() + " bergabung ke room."
        );

        sendRoomSnapshot(room);
    }

    private void handleRemovePlayer(
            ClientHandler handler,
            NetworkMessage message
    ) {
        Player host = handler.getPlayer();

        int targetId = Integer.parseInt(message.getField(0));

        Room room = roomService.getRoomForPlayer(host.getId());

        if (room == null) {
            sendError(handler, "Anda tidak berada dalam room.");
            return;
        }

        if (!roomService.removePlayer(host, targetId)) {
            sendError(handler, "Anda tidak memiliki izin mengeluarkan pemain.");
            return;
        }

        ClientHandler targetHandler = findHandler(targetId);

        if (targetHandler != null) {
            targetHandler.send(new NetworkMessage(
                MessageType.PLAYER_REMOVED,
                0, 0, message.getRequestId(),
                "Anda dikeluarkan dari room."
            ));
        }

        addSystemLog(room, "Seorang pemain dikeluarkan oleh Host.");

        sendRoomSnapshot(room);
    }

    private void handleStartMatch(ClientHandler handler) {
        Player host = handler.getPlayer();

        Room room = roomService.getRoomForPlayer(host.getId());

        if (room == null || !room.isHost(host)) {
            sendError(handler, "Hanya Host yang dapat memulai pertandingan.");
            return;
        }

        if (!roomService.markPlaying(host)) {
            sendError(handler, "Minimal 6 pemain terhubung diperlukan.");
            return;
        }

        // GameEngine adalah pemilik seluruh proses permainan.
        gameEngine.startMatch(room);

        GameState state = gameEngine.getState();

        if (state == null) {
            sendError(handler, "Game gagal dimulai.");
            return;
        }

        // Role hanya dikirim kepada pemilik role tersebut.
        for (Player player : state.getPlayers()) {
            Role role = player.getRole();

            if (role != null) {
                sendPrivate(player.getId(), new NetworkMessage(
                    MessageType.ROLE_ASSIGNED,
                    state.getMatchId(),
                    state.getPhaseId(),
                    0,
                    role.getRoleType().name(),
                    role.getFaction().name()
                ));
            }
        }

        addSystemLog(room, "Pertandingan dimulai.");

        sendRoomSnapshot(room);
    }

    private void handleNightAction(
            ClientHandler handler,
            NetworkMessage message
    ) {
        GameState state = gameEngine.getState();

        if (state == null || message.getMatchId() != state.getMatchId()) {
            sendError(handler, "Pertandingan tidak ditemukan.");
            return;
        }

        String actionName = message.getField(0);
        int targetId = Integer.parseInt(message.getField(1));

        ActionType actionType = ActionType.valueOf(actionName);

        Player actor = handler.getPlayer();

        NightAction action = new NightAction(
            message.getRequestId(),
            actor.getId(),
            targetId,
            actionType,
            state.getRoundNumber(),
            message.getPhaseId()
        );

        boolean accepted = gameEngine.submitNightAction(action);

        handler.send(new NetworkMessage(
            MessageType.ACTION_RESULT,
            state.getMatchId(),
            state.getPhaseId(),
            message.getRequestId(),
            String.valueOf(accepted),
            accepted ? "Aksi diterima." : "Aksi ditolak."
        ));
    }

    private void handleDayVote(
            ClientHandler handler,
            NetworkMessage message
    ) {
        GameState state = gameEngine.getState();

        if (state == null || message.getMatchId() != state.getMatchId()) {
            sendError(handler, "Pertandingan tidak ditemukan.");
            return;
        }

        if (message.getPhaseId() != state.getPhaseId()) {
            sendError(handler, "Permintaan berasal dari fase yang sudah berakhir.");
            return;
        }

        int targetId = Integer.parseInt(message.getField(0));

        Player voter = handler.getPlayer();

        VoteRecord vote = new VoteRecord(
            voter.getId(),
            targetId,
            VoteType.DAY_LYNCH
        );

        boolean accepted = gameEngine.submitDayVote(vote);

        handler.send(new NetworkMessage(
            MessageType.VOTE_RESULT,
            state.getMatchId(),
            state.getPhaseId(),
            message.getRequestId(),
            String.valueOf(accepted),
            accepted ? "Vote diterima." : "Vote ditolak."
        ));
    }

    private void handleChat(
            ClientHandler handler,
            NetworkMessage message
    ) {
        String channelName = message.getField(0);
        String content = message.getField(1);

        ChatChannel channel = ChatChannel.valueOf(channelName);

        GameState state = gameEngine.getState();

        GamePhase phase = state == null
                ? GamePhase.LOBBY
                : state.getGamePhase();

        ChatMessage chat = chatService.sendMessage(
            handler.getPlayer(),
            channel,
            content,
            phase
        );

        if (chat == null) {
            sendError(handler, "Anda tidak memiliki izin mengirim pesan.");
            return;
        }

        Room room = roomService.getRoomForPlayer(
            handler.getPlayer().getId()
        );

        if (room == null) {
            sendError(handler, "Anda tidak berada dalam room.");
            return;
        }

        broadcastChatToAuthorizedPlayers(room, chat);
    }

    private void broadcastChatToAuthorizedPlayers(
            Room room,
            ChatMessage chat
    ) {
        NetworkMessage message = new NetworkMessage(
            MessageType.CHAT_MESSAGE,
            gameEngine.getState() == null
                ? 0
                : gameEngine.getState().getMatchId(),
            gameEngine.getState() == null
                ? 0
                : gameEngine.getState().getPhaseId(),
            0,
            String.valueOf(chat.getId()),
            chat.getSenderName(),
            chat.getChannel().name(),
            chat.getContent(),
            chat.getSentAt().toString()
        );

        synchronized (clients) {
            for (ClientHandler client : clients) {
                Player recipient = client.getPlayer();

                if (recipient == null) {
                    continue;
                }

                if (room.findPlayerById(recipient.getId()) == null) {
                    continue;
                }

                if (chatService.canRead(recipient, chat.getChannel())) {
                    client.send(message);
                }
            }
        }
    }

    private void addSystemLog(Room room, String content) {
        ChatMessage message = chatService.addSystemLog(content);

        if (message != null) {
            broadcastChatToAuthorizedPlayers(room, message);
        }
    }

    private void sendRoomSnapshot(Room room) {
        if (room == null) {
            return;
        }

        GameState state = gameEngine.getState();

        synchronized (clients) {
            for (ClientHandler client : clients) {
                Player recipient = client.getPlayer();

                if (recipient == null ||
                    room.findPlayerById(recipient.getId()) == null) {
                    continue;
                }

                client.send(new NetworkMessage(
                    MessageType.ROOM_UPDATED,
                    state == null ? 0 : state.getMatchId(),
                    state == null ? 0 : state.getPhaseId(),
                    0,
                    room.getRoomCode(),
                    room.getStatus().name(),
                    String.valueOf(room.getPlayerCount()),
                    String.valueOf(room.getMaxPlayers())
                ));

                for (Player target : room.getPlayers()) {
                    String roleName = "UNASSIGNED";

                    if (target.getRole() != null) {
                        if (target.getId() == recipient.getId() ||
                            !target.isAlive()) {
                            roleName = target.getRole().getRoleType().name();
                        } else {
                            roleName = "UNKNOWN";
                        }
                    }

                    client.send(new NetworkMessage(
                        MessageType.PLAYER_INFO,
                        state == null ? 0 : state.getMatchId(),
                        state == null ? 0 : state.getPhaseId(),
                        0,
                        String.valueOf(target.getId()),
                        target.getDisplayName(),
                        target.getConnectionStatus().name(),
                        String.valueOf(target.isAlive()),
                        String.valueOf(target.isHost()),
                        roleName
                    ));
                }
            }
        }
    }

    private ClientHandler findHandler(int playerId) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                Player player = client.getPlayer();

                if (player != null && player.getId() == playerId) {
                    return client;
                }
            }
        }

        return null;
    }

    private void sendError(ClientHandler handler, String message) {
        handler.send(new NetworkMessage(
            MessageType.ERROR,
            0, 0, 0,
            message
        ));
    }

    public void broadcast(NetworkMessage message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.send(message);
            }
        }
    }

    public void broadcast(String message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.sendRaw(message);
            }
        }
    }

    public void sendPrivate(int playerId, String message) {
        sendPrivate(
            playerId,
            new NetworkMessage(
                MessageType.PRIVATE_NOTICE,
                0, 0, 0,
                message
            )
        );
    }

    public void sendPrivate(int playerId, NetworkMessage message) {
        ClientHandler handler = findHandler(playerId);

        if (handler != null) {
            handler.send(message);
        }
    }

    public void handleClientDisconnected(ClientHandler handler) {
        synchronized (clients) {
            clients.remove(handler);
        }

        Player player = handler.getPlayer();

        if (player == null) {
            return;
        }

        Room room = roomService.getRoomForPlayer(player.getId());

        roomService.handleDisconnect(player);

        if (room != null) {
            if (room.getStatus() == model.enums.RoomStatus.CLOSED) {
                broadcastToRoom(
                    room,
                    new NetworkMessage(
                        MessageType.ROOM_CLOSED,
                        0, 0, 0,
                        "Host terputus. Room ditutup."
                    )
                );
            } else {
                addSystemLog(
                    room,
                    player.getDisplayName() + " terputus dari server."
                );

                sendRoomSnapshot(room);
            }
        }
    }

    private void broadcastToRoom(Room room, NetworkMessage message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                Player player = client.getPlayer();

                if (player != null &&
                    room.findPlayerById(player.getId()) != null) {
                    client.send(message);
                }
            }
        }
    }

    // Callback dari GameEngine.

    @Override
    public void onPhaseChanged(
            GamePhase phase,
            int roundNumber,
            int phaseId,
            int durationSeconds
    ) {
        GameState state = gameEngine.getState();

        if (state == null) {
            return;
        }

        Room room = findMatchRoom();

        NetworkMessage message = new NetworkMessage(
            MessageType.PHASE_CHANGED,
            state.getMatchId(),
            phaseId,
            0,
            phase.name(),
            String.valueOf(roundNumber),
            String.valueOf(durationSeconds)
        );

        if (room != null) {
            broadcastToRoom(room, message);
        }
    }

    @Override
    public void onEliminationsResolved(
            GamePhase phase,
            ArrayList<DeathEvent> events
    ) {
        GameState state = gameEngine.getState();

        if (state == null) {
            return;
        }

        Room room = findMatchRoom();

        if (room == null) {
            return;
        }

        for (DeathEvent event : events) {
            Player target = state.findPlayerById(event.getTargetId());

            if (target == null) {
                continue;
            }

            String roleName = "UNKNOWN";

            if (!event.isBlocked() &&
                !target.isAlive() &&
                target.getRole() != null) {
                roleName = target.getRole().getRoleType().name();
            }

            broadcastToRoom(room, new NetworkMessage(
                MessageType.PLAYER_ELIMINATED,
                state.getMatchId(),
                state.getPhaseId(),
                0,
                String.valueOf(target.getId()),
                event.getCause().name(),
                String.valueOf(event.isBlocked()),
                roleName
            ));
        }

        sendRoomSnapshot(room);
    }

    @Override
    public void onPrivateNotice(int playerId, String message) {
        sendPrivate(playerId, message);
    }

    @Override
    public void onMatchFinished(MatchResult result) {
        Room room = findMatchRoom();
        if (room == null || result == null) {
            return;
        }

        GameState state = gameEngine.getState();
        if (state != null) {
            for (Player player : state.getPlayers()) {
                Role role = player.getRole();
                if (role == null) {
                    continue;
                }

                broadcastToRoom(room, new NetworkMessage(
                    MessageType.ROLE_REVEAL,
                    result.getMatchId(),
                    state.getPhaseId(),
                    0,
                    String.valueOf(player.getId()),
                    player.getDisplayName(),
                    role.getRoleType().name(),
                    role.getFaction().name()
                ));
            }
        }

        String winner = result.getWinner() == null
            ? "NONE"
            : result.getWinner().name();

        broadcastToRoom(room, new NetworkMessage(
            MessageType.MATCH_FINISHED,
            result.getMatchId(),
            state == null ? 0 : state.getPhaseId(),
            0,
            winner,
            result.getOutcome().name(),
            String.valueOf(result.getTotalRounds()),
            result.getStartedAt() == null ? "" : result.getStartedAt().toString(),
            result.getFinishedAt() == null ? "" : result.getFinishedAt().toString()
        ));
    }

    private Room findMatchRoom() {
        ArrayList<Room> allRooms = roomService.getRooms();

        for (Room room : allRooms) {
            if (room.getStatus() == model.enums.RoomStatus.PLAYING) {
                return room;
            }
        }

        return null;
    }
}