// TIO

package network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

import model.Player;
import model.PlayerAccount;
import model.Room;
import model.enums.RoomStatus;

import service.AccountService;
import service.ChatService;
import service.GameEngine;
import service.RoomService;
import service.PlayerProfileService;

public class GameServer {

    public static final int DEFAULT_PORT = 5000;

    private final RoomService roomService;
    private final GameEngine gameEngine;
    private final ServerGameBroadcaster broadcaster;
    private final ServerMessageRouter router;
    private final PlayerProfileService profileService;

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

        this.roomService = roomService;
        this.gameEngine = gameEngine;

        ChatService existingChatService = gameEngine.getChatService();
        ChatService chatService = existingChatService != null
                ? existingChatService
                : new ChatService();

        this.clients = new ArrayList<>();
        this.running = false;
        this.nextPlayerId = 0;

        this.broadcaster = new ServerGameBroadcaster(this, roomService, gameEngine, chatService);
        this.profileService = new PlayerProfileService();
        this.router = new ServerMessageRouter(
            this,
            accountService,
            roomService,
            gameEngine,
            chatService,
            broadcaster,
            profileService
        );

        // Server menerima event dari GameEngine.
        this.gameEngine.setEventListener(broadcaster);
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
            () -> acceptConnections(),
            "werewolf-server-accept"
        );

        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptConnections() {
        while (running) {
            Socket socket = null;
            try {
                socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(this, socket);

                synchronized (clients) {
                    if (!running) {
                        handler.closeConnection();
                        return;
                    }
                    clients.add(handler);
                }

                handler.start();

            } catch (IOException e) {
                if (socket != null) {
                    try {
                        socket.close();
                    } catch (IOException ignored) {
                        // Socket gagal ditutup.
                    }
                }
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
        gameEngine.getPhaseTimer().stop();

        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Gagal menutup server socket.");
        }

        ArrayList<ClientHandler> copy = snapshotClients();
        synchronized (clients) {
            clients.clear();
        }
        for (ClientHandler client : copy) {
            client.closeConnection();
        }
    }

    public boolean isRunning() {
        return running;
    }

    public void handleMessage(ClientHandler handler, NetworkMessage message) {
        router.route(handler, message);
    }

    public void handleClientDisconnected(ClientHandler handler) {
        synchronized (clients) {
            clients.remove(handler);
        }

        if (!running) {
            return;
        }

        Player player = handler.getPlayer();
        if (player == null) {
            return;
        }

        Room room = roomService.getRoomForPlayer(player.getId());
        boolean wasPlaying = room != null && room.getStatus() == RoomStatus.PLAYING;

        roomService.handleDisconnect(player);

        if (wasPlaying) {
            gameEngine.handlePlayerDisconnect(player.getId());
        }

        if (room == null) {
            return;
        }

        if (room.getStatus() == RoomStatus.CLOSED) {
            if (!wasPlaying) {
                broadcastToRoom(
                    room,
                    new NetworkMessage(
                        MessageType.ROOM_CLOSED,
                        0, 0, 0,
                        "Host terputus. Room ditutup."
                    )
                );
            }
            return;
        }

        broadcaster.addSystemLog(
            room,
            player.getDisplayName() + " terputus dari server."
        );
        broadcaster.sendRoomSnapshot(room);
        if (wasPlaying) {
            broadcaster.broadcastVoteSnapshot(room);
        }
    }

    ArrayList<ClientHandler> snapshotClients() {
        synchronized (clients) {
            return new ArrayList<>(clients);
        }
    }

    boolean isAccountLoggedIn(int accountId) {
        if (accountId <= 0) {
            return false;
        }
        for (ClientHandler client : snapshotClients()) {
            Player player = client.getPlayer();
            if (player != null
                    && player.getAccount() != null
                    && player.getAccount().getId() == accountId) {
                return true;
            }
        }
        return false;
    }

    synchronized Player tryRegisterAuthenticatedPlayer(
            ClientHandler handler,
            PlayerAccount account,
            String displayName
    ) {
        if (account != null && isAccountLoggedIn(account.getId())) {
            return null;
        }
        Player player = new Player(++nextPlayerId, account, displayName, false);
        handler.setPlayer(player);
        return player;
    }

    ClientHandler findHandler(int playerId) {
        for (ClientHandler client : snapshotClients()) {
            Player player = client.getPlayer();
            if (player != null && player.getId() == playerId) {
                return client;
            }
        }
        return null;
    }

    void sendError(ClientHandler handler, int requestId, String message) {
        handler.send(new NetworkMessage(
            MessageType.ERROR,
            0, 0, requestId,
            message
        ));
    }

    void broadcastToRoom(Room room, NetworkMessage message) {
        for (ClientHandler client : snapshotClients()) {
            Player player = client.getPlayer();
            if (player != null && room.findPlayerById(player.getId()) != null) {
                client.send(message);
            }
        }
    }

    public void broadcast(NetworkMessage message) {
        for (ClientHandler client : snapshotClients()) {
            client.send(message);
        }
    }

    public void broadcast(String message) {
        for (ClientHandler client : snapshotClients()) {
            client.sendRaw(message);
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
}
