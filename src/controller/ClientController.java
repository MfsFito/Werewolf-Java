// TIO

package controller;

import model.enums.ActionType;
import model.enums.ChatChannel;
import network.GameClient;
import network.GameClientListener;
import network.MessageType;
import network.NetworkMessage;
import view.GamePanel;
import view.LobbyPanel;

import javax.swing.SwingUtilities;
import java.io.IOException;

/**
 * Penghubung View dengan GameClient.
 * Pesan jaringan diterima di background thread dan diproses pada Swing EDT.
 */
public class ClientController implements GameClientListener {

    private final GameClient client;

    private LobbyPanel lobbyPanel;
    private GamePanel gamePanel;

    private int playerId = -1;
    private String username;
    private int currentMatchId;
    private int currentPhaseId;
    private int nextRequestId;

    private Runnable onMatchStarted;
    private AuthListener authListener;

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
        this.client.setListener(this);
    }

    // ---------- Koneksi ----------

    public void connect(String host, int port) throws IOException {
        client.connect(host, port);
    }

    public void connectToServer(String host, int port) throws IOException {
        connect(host, port);
    }

    public void disconnect() {
        client.disconnect();
    }

    public boolean isConnected() {
        return client.isConnected();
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

    public void removePlayer(int targetPlayerId) {
        send(MessageType.REMOVE_PLAYER, 0, 0, String.valueOf(targetPlayerId));
    }

    public void startMatch() {
        send(MessageType.START_MATCH, 0, 0);
    }

    // ---------- Aksi pertandingan ----------

    public void submitNightAction(ActionType actionType, int targetId) {
        if (actionType == null) return;
        send(
            MessageType.NIGHT_ACTION,
            currentMatchId,
            currentPhaseId,
            actionType.name(),
            String.valueOf(targetId)
        );
    }

    public void submitDayVote(int targetId) {
        send(
            MessageType.DAY_VOTE,
            currentMatchId,
            currentPhaseId,
            String.valueOf(targetId)
        );
    }

    public void sendChat(ChatChannel channel, String content) {
        if (channel == null || content == null) return;
        send(
            MessageType.CHAT_SEND,
            currentMatchId,
            currentPhaseId,
            channel.name(),
            content
        );
    }

    private void send(MessageType type, int matchId, int phaseId, String... fields) {
        NetworkMessage message = new NetworkMessage(
            type,
            matchId,
            phaseId,
            ++nextRequestId,
            fields
        );

        try {
            client.send(message);
        } catch (IOException e) {
            showConnectionError("Tidak dapat mengirim pesan: " + e.getMessage());
        }
    }

    // ---------- Registrasi View ----------

    public void setLobbyPanel(LobbyPanel lobbyPanel) {
        this.lobbyPanel = lobbyPanel;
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

    public void setAuthListener(AuthListener authListener) {
        this.authListener = authListener;
    }

    // ---------- Callback GameClient ----------

    @Override
    public void onMessage(NetworkMessage message) {
        SwingUtilities.invokeLater(() -> handleMessageOnEDT(message));
    }

    private void handleMessageOnEDT(NetworkMessage message) {
        if (message == null) return;

        switch (message.getType()) {

            case AUTH_OK:
                playerId = parseInt(message.getField(0), -1);
                username = message.getField(1);
                if (lobbyPanel != null) lobbyPanel.setLocalPlayerId(playerId);
                if (gamePanel != null) gamePanel.setLocalPlayerId(playerId);
                if (authListener != null) authListener.onAuthSuccess(playerId, username);
                break;

            case AUTH_FAILED:
                if (authListener != null) {
                    authListener.onAuthFailure(message.getField(0));
                } else {
                    showConnectionError(message.getField(0));
                }
                break;

            case ERROR:
                showConnectionError(message.getField(0));
                break;

            case ROOM_CREATED:
            case ROOM_JOINED: {
                String code = message.getField(0);
                String status = message.getField(1);
                int maxPlayers = parseInt(message.getField(2), 12);
                if (lobbyPanel != null) {
                    lobbyPanel.setRoomInfo(code, status, 1, maxPlayers);
                    lobbyPanel.showStatus(
                        message.getType() == MessageType.ROOM_CREATED
                            ? "Room berhasil dibuat. Bagikan kode kepada teman."
                            : "Berhasil bergabung ke room."
                    );
                }
                break;
            }

            case ROOM_UPDATED: {
                String code = message.getField(0);
                String status = message.getField(1);
                int count = parseInt(message.getField(2), 0);
                int max = parseInt(message.getField(3), 12);

                if (lobbyPanel != null) {
                    lobbyPanel.beginPlayerSnapshot();
                    lobbyPanel.setRoomInfo(code, status, count, max);
                }
                if (gamePanel != null) {
                    gamePanel.beginPlayerSnapshot();
                }
                break;
            }

            case PLAYER_INFO: {
                int id = parseInt(message.getField(0), -1);
                String name = message.getField(1);
                String connection = message.getField(2);
                boolean alive = Boolean.parseBoolean(message.getField(3));
                boolean host = Boolean.parseBoolean(message.getField(4));
                String role = message.getField(5);

                if (lobbyPanel != null) {
                    lobbyPanel.updatePlayer(id, name, connection, alive, host, role);
                }
                if (gamePanel != null) {
                    gamePanel.updatePlayer(id, name, connection, alive, host, role);
                }
                break;
            }

            case PLAYER_REMOVED:
            case ROOM_LEFT:
            case ROOM_CLOSED:
                if (lobbyPanel != null) {
                    lobbyPanel.clearRoom();
                    lobbyPanel.showStatus(message.getField(0));
                }
                break;

            case PHASE_CHANGED: {
                currentMatchId = message.getMatchId();
                currentPhaseId = message.getPhaseId();

                String phase = message.getField(0);
                int round = parseInt(message.getField(1), 0);
                int duration = parseInt(message.getField(2), 0);

                if (gamePanel != null) {
                    gamePanel.updatePhase(phase, round, duration);
                }

                if ("NIGHT".equals(phase) && onMatchStarted != null) {
                    onMatchStarted.run();
                    onMatchStarted = null;
                }
                break;
            }

            case ROLE_ASSIGNED:
                if (gamePanel != null) {
                    gamePanel.setPrivateRole(message.getField(0), message.getField(1));
                }
                break;

            case ACTION_RESULT:
                if (gamePanel != null) {
                    gamePanel.updateActionResult(
                        Boolean.parseBoolean(message.getField(0)),
                        message.getField(1)
                    );
                }
                break;

            case VOTE_RESULT:
                if (gamePanel != null) {
                    gamePanel.updateVoteResult(
                        Boolean.parseBoolean(message.getField(0)),
                        message.getField(1)
                    );
                }
                break;

            case CHAT_MESSAGE: {
                // Format server: id, senderName, channel, content, sentAt.
                String sender = message.getField(1);
                ChatChannel channel;
                try {
                    channel = ChatChannel.valueOf(message.getField(2));
                } catch (Exception ex) {
                    break;
                }
                String content = message.getField(3);

                if (gamePanel != null) {
                    gamePanel.appendChatMessage(channel, sender, content);
                }
                if (lobbyPanel != null && channel == ChatChannel.SYSTEM_LOG) {
                    lobbyPanel.appendSystemLog(sender + ": " + content);
                }
                break;
            }

            case PRIVATE_NOTICE:
                if (gamePanel != null) {
                    gamePanel.showPrivateNotice(message.getField(0));
                }
                break;

            case PLAYER_ELIMINATED: {
                int id = parseInt(message.getField(0), -1);
                String cause = message.getField(1);
                boolean blocked = Boolean.parseBoolean(message.getField(2));
                String role = message.getField(3);
                if (gamePanel != null) {
                    gamePanel.showElimination(id, cause, blocked, role);
                }
                break;
            }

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
                if (gamePanel != null) {
                    gamePanel.showMatchResult(
                        message.getField(0),
                        message.getField(1)
                    );
                }
                break;

            default:
                break;
        }
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            if (lobbyPanel != null) {
                lobbyPanel.showStatus(reason);
            }
            if (gamePanel != null) {
                gamePanel.showStatus(reason);
            }
        });
    }

    private void showConnectionError(String message) {
        String safeMessage = message == null ? "Terjadi kesalahan." : message;
        if (gamePanel != null) {
            gamePanel.showStatus(safeMessage);
        } else if (lobbyPanel != null) {
            lobbyPanel.showStatus(safeMessage);
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    public int getPlayerId() {
        return playerId;
    }

    public String getUsername() {
        return username;
    }
}