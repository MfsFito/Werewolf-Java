# Werewolf: Hollow Night — Kode View Anggota 2 (Revisi MVP)

Dokumen ini berisi kode lengkap untuk file View/Controller Anggota 2 yang ditambah atau diganti. Bukan ZIP; setiap blok kode disalin ke file dengan path yang tertulis.

## Keputusan yang diterapkan

- Tidak ada Bot dan tidak ada tombol Ready pada MVP.
- Batas room mengikuti PRD/Class Diagram: minimum 6, maksimum 12 pemain. Kapasitas room pada UI ini ditetapkan maksimum 12.
- Host tetap `Player` dengan `isHost`, bukan class terpisah.
- Tampilan game tiga kolom: roster kiri, stage tengah, chat kanan.
- Public, Werewolf, Ghost, dan System Log memiliki aturan akses berbeda. UI hanya mengatur kontrol; server tetap validator.
- Voting siang mengikuti dua interaksi yang sudah dibuat Anggota 3: klik pertama mencatat pilihan, klik kedua mengunci/mengganti lalu mengunci.
- Timer di GamePanel hanya untuk tampilan. Timer otoritatif tetap milik Host.
- Kode memakai Java Swing standar dari praktikum: `JPanel`, `JButton`, `JList`, `JTabbedPane`, `JDialog`, `CardLayout`, `BorderLayout`, `GridLayout`, `Timer`, dan EDT. Tidak memerlukan library UI eksternal.

## File yang diganti dan ditambahkan

```text
src/
├── controller/
│   └── ClientController.java           (GANTI)
├── network/
│   └── MessageType.java                (GANTI)
└── view/
    ├── LobbyPanel.java                 (GANTI)
    ├── GamePanel.java                  (GANTI)
    └── dialog/
        ├── ConfirmActionDialog.java    (BARU)
        ├── CreateJoinRoomDialog.java   (BARU)
        ├── DawnResolutionDialog.java   (BARU)
        ├── FullGameLogDialog.java      (BARU)
        └── RoleRevealResultDialog.java (BARU)
```

## Prasyarat integrasi

Kode ini memakai kontrak yang sudah dibuat sebelumnya: `GameClient.setListener()`, `GameClient.connect()`, `GameClient.send()`, `GameClient.disconnect()`, `NetworkMessage` (constructor `(MessageType, int matchId, int phaseId, int requestId, String... fields)` dan getter `getType()`, `getField()`, `getMatchId()`, `getPhaseId()`), `Room.MIN_PLAYERS`, `Room.MAX_PLAYERS`, serta enum dari Anggota 3 `ActionType`, `ChatChannel`, dan `GamePhase`.

`PlayerAccount`, `AccountService`, database, DAO, `GameEngine`, Role, dan state tidak dibuat ulang. File-file tersebut tetap milik Anggota 1 dan 3.

## `src/network/MessageType.java`

Enum jenis pesan jaringan (ditambah ROLE_REVEAL).

```java
package network;

public enum MessageType {
    AUTH_LOGIN,
    AUTH_REGISTER,
    AUTH_OK,
    AUTH_FAILED,

    CREATE_ROOM,
    JOIN_ROOM,
    REMOVE_PLAYER,
    START_MATCH,
    ROOM_CREATED,
    ROOM_JOINED,
    ROOM_UPDATED,
    ROOM_LEFT,
    ROOM_CLOSED,
    PLAYER_INFO,
    PLAYER_REMOVED,

    NIGHT_ACTION,
    ACTION_RESULT,
    DAY_VOTE,
    VOTE_RESULT,
    PHASE_CHANGED,
    ROLE_ASSIGNED,
    PLAYER_ELIMINATED,
    ROLE_REVEAL,
    MATCH_FINISHED,

    CHAT_SEND,
    CHAT_MESSAGE,
    PRIVATE_NOTICE,

    ERROR
}
```

## `src/controller/ClientController.java`

Controller lengkap yang menghubungkan View dengan GameClient, termasuk callback autentikasi untuk LoginPanel milik Anggota 1.

```java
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
```

## `src/view/LobbyPanel.java`

Lobby 6–12 pemain tanpa Bot dan tanpa tombol Ready.

```java
package view;

import controller.ClientController;
import model.Room;
import view.dialog.ConfirmActionDialog;
import view.dialog.CreateJoinRoomDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.File;
import javax.swing.ImageIcon;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tampilan lobby. Tidak mengatur aturan room; semua perubahan dikirim ke server
 * melalui ClientController dan divalidasi oleh RoomService.
 */
public class LobbyPanel extends JPanel {

    private static final Color BG = new Color(13, 23, 52);
    private static final Color PANEL = new Color(23, 37, 65);
    private static final Color CARD = new Color(31, 48, 80);
    private static final Color TEXT = new Color(242, 245, 252);
    private static final Color MUTED = new Color(173, 188, 211);
    private static final Color GOLD = new Color(230, 177, 83);
    private static final Color GREEN = new Color(84, 190, 137);
    private static final Color RED = new Color(210, 91, 99);

    private final ClientController controller;
    private final Map<Integer, PlayerRow> players = new LinkedHashMap<>();

    private final JLabel roomNameLabel = new JLabel("Balai Desa");
    private final JLabel roomCodeLabel = new JLabel("Kode Room: -");
    private final JLabel serverAddressLabel = new JLabel("Server: belum terhubung");
    private final JLabel roomStatusLabel = new JLabel("BELUM MEMILIKI ROOM");
    private final JLabel playerCountLabel = new JLabel("0 / 12 pemain");
    private final JLabel statusLabel = new JLabel("Buat room atau gabung menggunakan kode dari Host.");

    private final DefaultListModel<PlayerRow> playerListModel = new DefaultListModel<>();
    private final JList<PlayerRow> playerList = new JList<>(playerListModel);
    private final JTextArea activityArea = new JTextArea();

    private final JButton createRoomButton = new JButton("Buat Room");
    private final JButton joinRoomButton = new JButton("Gabung Room");
    private final JButton copyCodeButton = new JButton("Salin Kode");
    private final JButton removePlayerButton = new JButton("Keluarkan Pemain");
    private final JButton startMatchButton = new JButton("Mulai Pertandingan");

    private int localPlayerId;
    private int selectedPlayerId = -1;
    private int maxPlayers = Room.MAX_PLAYERS;
    private String roomCode = "";
    private String roomStatus = "CLOSED";
    private boolean localHost;

    public LobbyPanel(ClientController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("ClientController tidak boleh null.");
        }

        this.controller = controller;
        this.localPlayerId = controller.getPlayerId();
        controller.setLobbyPanel(this);

        buildUI();
        updateControls();
    }

    private void buildUI() {
        setLayout(new BorderLayout(14, 14));
        setBackground(BG);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBackground(PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(57, 77, 110), 1, true),
            new EmptyBorder(14, 16, 14, 16)
        ));

        roomNameLabel.setFont(new Font("Georgia", Font.BOLD, 24));
        roomNameLabel.setForeground(TEXT);
        roomCodeLabel.setForeground(GOLD);
        roomCodeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        serverAddressLabel.setForeground(MUTED);
        serverAddressLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(roomNameLabel);
        left.add(Box.createVerticalStrut(5));
        left.add(roomCodeLabel);
        left.add(serverAddressLabel);

        roomStatusLabel.setForeground(GOLD);
        roomStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        playerCountLabel.setForeground(GREEN);
        playerCountLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        right.add(roomStatusLabel);
        right.add(playerCountLabel);
        styleButton(copyCodeButton, CARD, TEXT);
        right.add(copyCodeButton);

        header.add(left, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);

        copyCodeButton.addActionListener(e -> copyRoomCode());
        return header;
    }

    private JSplitPane buildCenter() {
        JPanel playersPanel = new JPanel(new BorderLayout(8, 8));
        playersPanel.setBackground(PANEL);
        playersPanel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(57, 77, 110), 1, true),
            new EmptyBorder(13, 13, 13, 13)
        ));

        JLabel playersTitle = heading("Warga di Balai Desa");
        playersPanel.add(playersTitle, BorderLayout.NORTH);

        playerList.setBackground(CARD);
        playerList.setForeground(TEXT);
        playerList.setSelectionBackground(new Color(67, 88, 132));
        playerList.setSelectionForeground(Color.WHITE);
        playerList.setFixedCellHeight(58);
        playerList.setCellRenderer(new PlayerListRenderer());
        playersPanel.add(new JScrollPane(playerList), BorderLayout.CENTER);

        JPanel activityPanel = new JPanel(new BorderLayout(8, 8));
        activityPanel.setBackground(PANEL);
        activityPanel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(57, 77, 110), 1, true),
            new EmptyBorder(13, 13, 13, 13)
        ));
        activityPanel.add(heading("Kronik Balai Desa"), BorderLayout.NORTH);

        activityArea.setEditable(false);
        activityArea.setLineWrap(true);
        activityArea.setWrapStyleWord(true);
        activityArea.setBackground(CARD);
        activityArea.setForeground(MUTED);
        activityArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        activityArea.setText("Belum ada aktivitas.\n\nBuat room atau gabung ke room teman untuk memulai.");
        activityPanel.add(new JScrollPane(activityArea), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, playersPanel, activityPanel);
        split.setResizeWeight(0.72);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);
        activityPanel.setPreferredSize(new Dimension(270, 300));
        return split;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setOpaque(false);

        JPanel roomActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        roomActions.setOpaque(false);

        styleButton(createRoomButton, new Color(55, 91, 166), Color.WHITE);
        styleButton(joinRoomButton, new Color(55, 91, 166), Color.WHITE);
        styleButton(removePlayerButton, new Color(119, 53, 61), Color.WHITE);
        styleButton(startMatchButton, new Color(111, 77, 177), Color.WHITE);

        roomActions.add(createRoomButton);
        roomActions.add(joinRoomButton);

        JPanel hostActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        hostActions.setOpaque(false);
        hostActions.add(removePlayerButton);
        hostActions.add(startMatchButton);

        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel bottom = new JPanel(new BorderLayout(8, 5));
        bottom.setOpaque(false);
        bottom.add(statusLabel, BorderLayout.NORTH);
        bottom.add(roomActions, BorderLayout.WEST);
        bottom.add(hostActions, BorderLayout.EAST);

        footer.add(bottom, BorderLayout.CENTER);

        createRoomButton.addActionListener(e -> createRoom());
        joinRoomButton.addActionListener(e -> joinRoom());
        removePlayerButton.addActionListener(e -> removeSelectedPlayer());
        startMatchButton.addActionListener(e -> startMatch());

        playerList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                PlayerRow selected = playerList.getSelectedValue();
                selectedPlayerId = selected == null ? -1 : selected.id;
                updateControls();
            }
        });

        return footer;
    }

    private void createRoom() {
        if (!ConfirmActionDialog.show(this, "Buat Room", "Buat room baru dengan kapasitas maksimal 12 pemain?")) {
            return;
        }
        controller.createRoom();
    }

    private void joinRoom() {
        String code = CreateJoinRoomDialog.askRoomCode(this);
        if (code != null && !code.trim().isEmpty()) {
            controller.joinRoom(code.trim());
        }
    }

    private void removeSelectedPlayer() {
        if (!localHost || selectedPlayerId < 0 || selectedPlayerId == localPlayerId) {
            showStatus("Pilih pemain lain. Hanya Host yang dapat mengeluarkan pemain.");
            return;
        }

        PlayerRow selected = players.get(selectedPlayerId);
        String name = selected == null ? "pemain ini" : selected.name;

        if (ConfirmActionDialog.show(this, "Keluarkan Pemain", "Keluarkan " + name + " dari room?")) {
            controller.removePlayer(selectedPlayerId);
        }
    }

    private void startMatch() {
        if (!localHost) {
            showStatus("Hanya Host yang dapat memulai pertandingan.");
            return;
        }
        if (getConnectedCount() < Room.MIN_PLAYERS) {
            showStatus("Minimal 6 pemain harus terhubung sebelum pertandingan dimulai.");
            return;
        }
        if (ConfirmActionDialog.show(this, "Mulai Pertandingan", "Semua pemain sudah siap. Mulai pertandingan?")) {
            controller.startMatch();
        }
    }

    private void copyRoomCode() {
        if (roomCode.isEmpty()) {
            showStatus("Belum ada kode room untuk disalin.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
            new java.awt.datatransfer.StringSelection(roomCode), null
        );
        showStatus("Kode room berhasil disalin.");
    }

    // ---------- API yang dipanggil ClientController ----------

    public void setLocalPlayerId(int playerId) {
        this.localPlayerId = playerId;
        updateControls();
    }

    public void setServerAddress(String address) {
        serverAddressLabel.setText("Server: " + (address == null ? "belum diketahui" : address));
    }

    public void setRoomInfo(String roomCode, String status, int playerCount, int maxPlayers) {
        this.roomCode = roomCode == null ? "" : roomCode;
        this.roomStatus = status == null ? "CLOSED" : status;
        this.maxPlayers = maxPlayers > 0 ? maxPlayers : Room.MAX_PLAYERS;

        roomNameLabel.setText(this.roomCode.isEmpty() ? "Balai Desa" : "Desa Hollow Night");
        roomCodeLabel.setText("Kode Room: " + (this.roomCode.isEmpty() ? "-" : this.roomCode));
        roomStatusLabel.setText(this.roomStatus);
        playerCountLabel.setText(playerCount + " / " + this.maxPlayers + " pemain");
        updateControls();
    }

    public void beginPlayerSnapshot() {
        players.clear();
        playerListModel.clear();
        selectedPlayerId = -1;
        updateControls();
    }

    public void updatePlayer(int id, String name, String connection, boolean alive,
                             boolean isHost, String role) {
        PlayerRow row = new PlayerRow(id, name, connection, alive, isHost, role);
        players.put(id, row);
        rebuildPlayerList();
        if (id == localPlayerId) {
            localHost = isHost;
        }
        updateControls();
    }

    public void removePlayer(int playerId) {
        players.remove(playerId);
        rebuildPlayerList();
        updateControls();
    }

    public void appendSystemLog(String message) {
        if (message == null || message.trim().isEmpty()) return;
        activityArea.append("\n" + message);
        activityArea.setCaretPosition(activityArea.getDocument().getLength());
    }

    public void showStatus(String message) {
        statusLabel.setText(message == null ? "" : message);
    }

    public void clearRoom() {
        roomCode = "";
        roomStatus = "CLOSED";
        localHost = false;
        players.clear();
        playerListModel.clear();
        roomNameLabel.setText("Balai Desa");
        roomCodeLabel.setText("Kode Room: -");
        roomStatusLabel.setText("BELUM MEMILIKI ROOM");
        playerCountLabel.setText("0 / 12 pemain");
        updateControls();
    }

    // ---------- Helper ----------

    private void rebuildPlayerList() {
        playerListModel.clear();
        for (PlayerRow row : players.values()) {
            playerListModel.addElement(row);
        }
    }

    private int getConnectedCount() {
        int count = 0;
        for (PlayerRow row : players.values()) {
            if ("CONNECTED".equals(row.connection)) count++;
        }
        return count;
    }

    private void updateControls() {
        boolean waiting = "WAITING".equals(roomStatus);
        boolean hasRoom = !roomCode.isEmpty();
        boolean host = localHost && waiting && hasRoom;

        createRoomButton.setEnabled(!hasRoom);
        joinRoomButton.setEnabled(!hasRoom);
        copyCodeButton.setEnabled(hasRoom);
        removePlayerButton.setEnabled(host && selectedPlayerId >= 0 && selectedPlayerId != localPlayerId);
        startMatchButton.setEnabled(host && getConnectedCount() >= Room.MIN_PLAYERS);
    }


    private static ImageIcon loadVillagerAvatar(int playerId, int size) {
        int number = Math.abs(playerId - 1) % 12 + 1;
        String path = String.format("resources/avatars/villagers/villager_%02d.png", number);
        File file = new File(path);
        if (!file.exists()) return null;
        ImageIcon original = new ImageIcon(path);
        return new ImageIcon(original.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }

    private static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Georgia", Font.BOLD, 18));
        return label;
    }

    private static void styleButton(JButton button, Color background, Color foreground) {
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(9, 13, 9, 13));
    }

    private static class PlayerRow {
        private final int id;
        private final String name;
        private final String connection;
        private final boolean alive;
        private final boolean host;
        private final String role;

        private PlayerRow(int id, String name, String connection, boolean alive, boolean host, String role) {
            this.id = id;
            this.name = name == null ? "Pemain" : name;
            this.connection = connection == null ? "DISCONNECTED" : connection;
            this.alive = alive;
            this.host = host;
            this.role = role == null ? "UNKNOWN" : role;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static class PlayerListRenderer extends JPanel implements ListCellRenderer<PlayerRow> {
        private final JLabel avatar = new JLabel("", SwingConstants.CENTER);
        private final JLabel name = new JLabel();
        private final JLabel details = new JLabel();

        private PlayerListRenderer() {
            setLayout(new BorderLayout(10, 4));
            setBorder(new EmptyBorder(7, 9, 7, 9));
            avatar.setPreferredSize(new Dimension(36, 36));
            avatar.setOpaque(true);
            avatar.setForeground(Color.WHITE);
            avatar.setBackground(new Color(66, 96, 151));
            add(avatar, BorderLayout.WEST);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            name.setForeground(TEXT);
            name.setFont(new Font("SansSerif", Font.BOLD, 13));
            details.setForeground(MUTED);
            details.setFont(new Font("SansSerif", Font.PLAIN, 11));
            text.add(name);
            text.add(Box.createVerticalStrut(3));
            text.add(details);
            add(text, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends PlayerRow> list, PlayerRow value,
                                                       int index, boolean selected, boolean focus) {
            ImageIcon icon = loadVillagerAvatar(value.id, 36);
            avatar.setIcon(icon);
            avatar.setText(icon == null
                ? (value.name.isEmpty() ? "?" : value.name.substring(0, 1).toUpperCase())
                : "");
            name.setText(String.format("#%02d  %s%s", value.id, value.name, value.host ? "  [HOST]" : ""));
            String roleText = value.id == -1 ? "" : (value.alive ? "Peran Tersembunyi" : value.role);
            details.setText((value.alive ? "Hidup" : "Gugur") + "  •  " + value.connection + "  •  " + roleText);
            setBackground(selected ? new Color(56, 75, 115) : CARD);
            return this;
        }
    }
}
```

## `src/view/GamePanel.java`

Game UI tiga kolom dengan CardLayout, roster, aksi, voting, chat, timer visual, toast, dan avatar dari resources.

```java
package view;

import controller.ClientController;
import model.enums.ActionType;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import view.dialog.ConfirmActionDialog;
import view.dialog.DawnResolutionDialog;
import view.dialog.FullGameLogDialog;
import view.dialog.RoleRevealResultDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.File;
import javax.swing.ImageIcon;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tampilan pertandingan tiga kolom: roster, stage, dan chat.
 * Semua aksi hanya dikirim ke ClientController; keputusan tetap di Host GameEngine.
 */
public class GamePanel extends JPanel {

    private static final Color NIGHT_BG = new Color(13, 23, 52);
    private static final Color NIGHT_PANEL = new Color(23, 37, 65);
    private static final Color NIGHT_CARD = new Color(31, 48, 80);
    private static final Color DAY_BG = new Color(45, 34, 28);
    private static final Color DAY_PANEL = new Color(59, 44, 35);
    private static final Color DAY_CARD = new Color(76, 57, 44);
    private static final Color TEXT = new Color(242, 245, 252);
    private static final Color MUTED = new Color(173, 188, 211);
    private static final Color GOLD = new Color(230, 177, 83);
    private static final Color GREEN = new Color(84, 190, 137);
    private static final Color RED = new Color(210, 91, 99);
    private static final Color BLUE = new Color(76, 123, 201);

    private final ClientController controller;
    private final Map<Integer, PlayerRow> players = new LinkedHashMap<>();
    private final ArrayList<String> systemLog = new ArrayList<>();
    private final ArrayList<String> dawnEvents = new ArrayList<>();
    private final ArrayList<String> finalRoles = new ArrayList<>();

    // Identitas pemain lokal dan informasi pertandingan.
    private int localPlayerId;
    private String localRole = "";
    private String localFaction = "";
    private boolean localAlive = true;
    private GamePhase currentPhase = GamePhase.LOBBY;
    private GamePhase previousPhase = GamePhase.LOBBY;
    private int currentRound;
    private int remainingSeconds;

    // Status aksi dan voting lokal. Server tetap memvalidasi semuanya.
    private int selectedTargetId = -1;
    private boolean nightActionPending;
    private boolean nightActionLocked;
    private int dayVoteInteractions;
    private boolean dayVotePending;
    private boolean dayVoteLocked;

    // Komponen roster.
    private final DefaultListModel<PlayerRow> rosterModel = new DefaultListModel<>();
    private final JList<PlayerRow> rosterList = new JList<>(rosterModel);
    private JToggleButton livingToggle;
    private JToggleButton eliminatedToggle;
    private boolean showEliminated;

    // Komponen stage.
    private final CardLayout stageLayout = new CardLayout();
    private final JPanel stageCards = new JPanel(stageLayout);
    private JLabel phaseTitleLabel;
    private JLabel roundTitleLabel;
    private JLabel timerLabel;
    private JLabel roleLabel;
    private JLabel instructionLabel;
    private JLabel toastLabel;
    private JPanel nightTargetGrid;
    private JPanel votingTargetGrid;
    private JButton nightActionButton;
    private JButton openLogButton;
    private JProgressBar timerBar;

    // Komponen chat.
    private final JTabbedPane chatTabs = new JTabbedPane();
    private final Map<ChatChannel, JTextArea> chatAreas = new LinkedHashMap<>();
    private JTextField chatInput;
    private JButton sendChatButton;
    private ChatChannel selectedChannel = ChatChannel.PUBLIC;

    // Ringkasan.
    private JLabel aliveCountLabel;
    private JLabel eliminatedCountLabel;
    private JLabel roundCountLabel;

    // Timer ini hanya untuk tampilan client; tidak pernah mengubah fase server.
    private Timer displayTimer;
    private Timer toastTimer;

    public GamePanel(ClientController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("ClientController tidak boleh null.");
        }
        this.controller = controller;
        this.localPlayerId = controller.getPlayerId();
        controller.setGamePanel(this);

        buildUI();
        updateRoster();
        updateChatPermissions();
        showStage("WAITING");
    }

    private void buildUI() {
        setLayout(new BorderLayout(10, 10));
        setBackground(NIGHT_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel rosterPanel = buildRosterPanel();
        JPanel stagePanel = buildStagePanel();
        JPanel chatPanel = buildChatPanel();

        rosterPanel.setPreferredSize(new Dimension(235, 0));
        chatPanel.setPreferredSize(new Dimension(285, 0));

        add(rosterPanel, BorderLayout.WEST);
        add(stagePanel, BorderLayout.CENTER);
        add(chatPanel, BorderLayout.EAST);
    }

    // =====================================================
    // ROSTER KIRI
    // =====================================================

    private JPanel buildRosterPanel() {
        JPanel panel = cardPanel(NIGHT_PANEL);
        panel.setLayout(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel title = heading("Warga Desa");

        livingToggle = new JToggleButton("Hidup");
        eliminatedToggle = new JToggleButton("Gugur");
        ButtonGroup group = new ButtonGroup();
        group.add(livingToggle);
        group.add(eliminatedToggle);
        livingToggle.setSelected(true);
        styleToggle(livingToggle);
        styleToggle(eliminatedToggle);

        JPanel filters = new JPanel(new GridLayout(1, 2, 5, 0));
        filters.setOpaque(false);
        filters.add(livingToggle);
        filters.add(eliminatedToggle);

        JPanel top = new JPanel(new BorderLayout(5, 8));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(filters, BorderLayout.SOUTH);

        rosterList.setBackground(NIGHT_CARD);
        rosterList.setForeground(TEXT);
        rosterList.setSelectionBackground(new Color(66, 88, 132));
        rosterList.setSelectionForeground(Color.WHITE);
        rosterList.setFixedCellHeight(54);
        rosterList.setCellRenderer(new RosterRenderer());

        JScrollPane scroll = new JScrollPane(rosterList);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(NIGHT_CARD);
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        aliveCountLabel = bodyLabel("Hidup: 0", GREEN);
        eliminatedCountLabel = bodyLabel("Gugur: 0", RED);
        roundCountLabel = bodyLabel("Ronde: 0", MUTED);

        JPanel summary = cardPanel(NIGHT_CARD);
        summary.setLayout(new GridLayout(3, 1, 4, 4));
        summary.setBorder(new EmptyBorder(9, 10, 9, 10));
        summary.add(aliveCountLabel);
        summary.add(eliminatedCountLabel);
        summary.add(roundCountLabel);

        JPanel bottom = new JPanel(new BorderLayout(4, 6));
        bottom.setOpaque(false);
        bottom.add(summary, BorderLayout.CENTER);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        livingToggle.addActionListener(e -> {
            showEliminated = false;
            updateRoster();
        });
        eliminatedToggle.addActionListener(e -> {
            showEliminated = true;
            updateRoster();
        });
        return panel;
    }

    private void updateRoster() {
        rosterModel.clear();
        for (PlayerRow player : players.values()) {
            if (showEliminated != !player.alive) continue;
            rosterModel.addElement(player);
        }

        int alive = countAlive();
        aliveCountLabel.setText("Pemain Hidup: " + alive);
        eliminatedCountLabel.setText("Pemain Gugur: " + (players.size() - alive));
        roundCountLabel.setText("Ronde: " + currentRound);
    }

    // =====================================================
    // STAGE TENGAH
    // =====================================================

    private JPanel buildStagePanel() {
        JPanel outer = new JPanel(new BorderLayout(8, 8));
        outer.setOpaque(false);

        JPanel stage = cardPanel(NIGHT_BG);
        stage.setLayout(new BorderLayout(10, 10));
        stage.setBorder(new EmptyBorder(12, 12, 12, 12));

        stage.add(buildStageHeader(), BorderLayout.NORTH);

        stageCards.setOpaque(false);
        stageCards.add(buildWaitingCard(), "WAITING");
        stageCards.add(buildNightIdleCard(), "NIGHT_IDLE");
        stageCards.add(buildNightActionCard(), "NIGHT_ACTION");
        stageCards.add(buildDawnCard(), "DAWN");
        stageCards.add(buildDiscussionCard(), "DAY_DISCUSSION");
        stageCards.add(buildVotingCard(), "DAY_VOTING");
        stageCards.add(buildFinishedCard(), "FINISHED");

        stage.add(stageCards, BorderLayout.CENTER);

        toastLabel = bodyLabel("", TEXT);
        toastLabel.setOpaque(true);
        toastLabel.setBackground(new Color(45, 65, 102));
        toastLabel.setBorder(new EmptyBorder(8, 10, 8, 10));
        toastLabel.setVisible(false);

        outer.add(stage, BorderLayout.CENTER);
        outer.add(toastLabel, BorderLayout.SOUTH);
        return outer;
    }

    private JPanel buildStageHeader() {
        JPanel header = cardPanel(NIGHT_CARD);
        header.setLayout(new BorderLayout(10, 5));
        header.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel emblem = heading("✦");
        emblem.setForeground(GOLD);
        emblem.setFont(new Font("Georgia", Font.BOLD, 28));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));

        phaseTitleLabel = heading("Menunggu Pertandingan");
        phaseTitleLabel.setFont(new Font("Georgia", Font.BOLD, 21));
        JLabel subtitle = bodyLabel("Werewolf: Hollow Night", MUTED);
        titlePanel.add(phaseTitleLabel);
        titlePanel.add(Box.createVerticalStrut(3));
        titlePanel.add(subtitle);

        JPanel status = new JPanel();
        status.setOpaque(false);
        status.setLayout(new BoxLayout(status, BoxLayout.Y_AXIS));
        roundTitleLabel = bodyLabel("Ronde 0", MUTED);
        timerLabel = heading("--:--");
        timerLabel.setForeground(GOLD);
        timerLabel.setFont(new Font("Monospaced", Font.BOLD, 22));
        status.add(roundTitleLabel);
        status.add(timerLabel);

        header.add(emblem, BorderLayout.WEST);
        header.add(titlePanel, BorderLayout.CENTER);
        header.add(status, BorderLayout.EAST);
        return header;
    }

    private JPanel buildWaitingCard() {
        JPanel panel = cardPanel(NIGHT_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = heading("Menunggu Para Pemain");
        JLabel text = bodyLabel("Host akan memulai pertandingan setelah minimal 6 pemain bergabung.", MUTED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(12));
        content.add(text);
        panel.add(content);
        return panel;
    }

    private JPanel buildNightIdleCard() {
        JPanel panel = cardPanel(NIGHT_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel moon = heading("☾");
        moon.setForeground(new Color(151, 184, 240));
        moon.setFont(new Font("Georgia", Font.BOLD, 64));
        JLabel title = heading("Malam Menyelimuti Desa");
        JLabel text = bodyLabel("Role kamu tidak memiliki aksi malam. Tunggu hingga fajar.", MUTED);
        moon.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(moon);
        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(text);
        panel.add(content);
        return panel;
    }

    private JPanel buildNightActionCard() {
        JPanel panel = cardPanel(NIGHT_BG);
        panel.setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        roleLabel = heading("Role: -");
        roleLabel.setForeground(GOLD);
        instructionLabel = bodyLabel("Pilih target untuk aksi malam.", MUTED);
        top.add(roleLabel);
        top.add(Box.createVerticalStrut(6));
        top.add(instructionLabel);

        nightTargetGrid = new JPanel(new GridLayout(0, 3, 8, 8));
        nightTargetGrid.setOpaque(false);
        JScrollPane scroll = new JScrollPane(nightTargetGrid);
        scroll.setBorder(null);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);

        nightActionButton = new JButton("Kirim Aksi Malam");
        styleButton(nightActionButton, GOLD, Color.BLACK);
        nightActionButton.setEnabled(false);
        nightActionButton.addActionListener(e -> submitNightAction());

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.setOpaque(false);
        bottom.add(bodyLabel("Aksi akan diperiksa oleh Host.", MUTED), BorderLayout.NORTH);
        bottom.add(nightActionButton, BorderLayout.SOUTH);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildDawnCard() {
        JPanel panel = cardPanel(DAY_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = heading("Fajar Menyingsing");
        title.setForeground(GOLD);
        JLabel text = bodyLabel("Host sedang menyelesaikan aksi malam dan efek eliminasi.", TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(text);
        panel.add(content);
        return panel;
    }

    private JPanel buildDiscussionCard() {
        JPanel panel = cardPanel(DAY_BG);
        panel.setLayout(new BorderLayout(10, 10));

        JLabel title = heading("Sidang Desa");
        title.setForeground(GOLD);
        title.setFont(new Font("Georgia", Font.BOLD, 29));

        JLabel text = bodyLabel("Diskusikan kejadian malam. Cari tahu siapa yang mencurigakan.", TEXT);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(title);
        center.add(Box.createVerticalStrut(12));
        center.add(text);
        center.add(Box.createVerticalStrut(22));
        center.add(bodyLabel("Public Chat aktif untuk pemain hidup. Pemain gugur hanya dapat membaca.", MUTED));

        openLogButton = new JButton("Buka Kronik Desa");
        styleButton(openLogButton, GOLD, Color.BLACK);
        openLogButton.addActionListener(e -> openFullLog());

        panel.add(center, BorderLayout.CENTER);
        panel.add(openLogButton, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildVotingCard() {
        JPanel panel = cardPanel(DAY_BG);
        panel.setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = heading("Voting Siang");
        title.setForeground(GOLD);
        JLabel hint = bodyLabel("Klik pertama memilih. Klik kedua mengunci atau mengganti lalu mengunci suara.", TEXT);
        top.add(title);
        top.add(Box.createVerticalStrut(6));
        top.add(hint);

        votingTargetGrid = new JPanel(new GridLayout(0, 3, 8, 8));
        votingTargetGrid.setOpaque(false);
        JScrollPane scroll = new JScrollPane(votingTargetGrid);
        scroll.setBorder(null);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFinishedCard() {
        JPanel panel = cardPanel(NIGHT_BG);
        panel.setLayout(new GridBagLayout());
        JLabel title = heading("Pertandingan Selesai");
        panel.add(title);
        return panel;
    }

    // =====================================================
    // CHAT KANAN
    // =====================================================

    private JPanel buildChatPanel() {
        JPanel panel = cardPanel(NIGHT_PANEL);
        panel.setLayout(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        panel.add(heading("Chat Desa"), BorderLayout.NORTH);

        addChatTab(ChatChannel.PUBLIC, "Diskusi");
        addChatTab(ChatChannel.WEREWOLF, "Serigala");
        addChatTab(ChatChannel.GHOST, "Arwah");
        addChatTab(ChatChannel.SYSTEM_LOG, "Kronik");

        chatInput = new JTextField();
        sendChatButton = new JButton("Kirim");
        styleButton(sendChatButton, BLUE, Color.WHITE);

        JPanel input = new JPanel(new BorderLayout(5, 5));
        input.setOpaque(false);
        input.add(chatInput, BorderLayout.CENTER);
        input.add(sendChatButton, BorderLayout.EAST);

        panel.add(chatTabs, BorderLayout.CENTER);
        panel.add(input, BorderLayout.SOUTH);

        chatTabs.addChangeListener(e -> {
            selectedChannel = selectedChatChannel();
            updateChatPermissions();
        });

        sendChatButton.addActionListener(e -> sendChat());
        chatInput.addActionListener(e -> sendChat());
        return panel;
    }

    private void addChatTab(ChatChannel channel, String title) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(NIGHT_CARD);
        area.setForeground(TEXT);
        area.setFont(new Font("SansSerif", Font.PLAIN, 12));
        area.setBorder(new EmptyBorder(8, 8, 8, 8));
        chatAreas.put(channel, area);
        chatTabs.addTab(title, new JScrollPane(area));
    }

    private ChatChannel selectedChatChannel() {
        switch (chatTabs.getSelectedIndex()) {
            case 0: return ChatChannel.PUBLIC;
            case 1: return ChatChannel.WEREWOLF;
            case 2: return ChatChannel.GHOST;
            case 3: return ChatChannel.SYSTEM_LOG;
            default: return ChatChannel.SYSTEM_LOG;
        }
    }

    private void updateChatPermissions() {
        if (chatInput == null || sendChatButton == null) return;

        boolean canWrite = false;
        if (selectedChannel == ChatChannel.PUBLIC) {
            canWrite = localAlive && currentPhase == GamePhase.DAY_DISCUSSION;
        } else if (selectedChannel == ChatChannel.WEREWOLF) {
            canWrite = localAlive && "WEREWOLF".equals(localRole) && currentPhase == GamePhase.NIGHT;
        } else if (selectedChannel == ChatChannel.GHOST) {
            canWrite = !localAlive;
        }

        chatInput.setEnabled(canWrite);
        sendChatButton.setEnabled(canWrite);
        chatInput.setToolTipText(canWrite ? "Tulis pesan..." : "Kanal ini sedang read-only atau tidak tersedia.");

        chatTabs.setEnabledAt(1, localAlive && "WEREWOLF".equals(localRole));
        chatTabs.setEnabledAt(2, !localAlive);
    }

    private void sendChat() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) return;

        if (selectedChannel == ChatChannel.SYSTEM_LOG) {
            showToast("Kronik hanya dapat dibaca.");
            return;
        }

        controller.sendChat(selectedChannel, text);
        chatInput.setText("");
    }

    // =====================================================
    // TARGET, AKSI, DAN VOTING
    // =====================================================

    private void refreshTargetCards() {
        if (nightTargetGrid != null) {
            nightTargetGrid.removeAll();
            for (PlayerRow player : players.values()) {
                if (!player.alive) continue;
                if (player.id == localPlayerId && !"GUARDIAN".equals(localRole)) continue;
                nightTargetGrid.add(createTargetButton(player, false));
            }
            nightTargetGrid.revalidate();
            nightTargetGrid.repaint();
        }

        if (votingTargetGrid != null) {
            votingTargetGrid.removeAll();
            for (PlayerRow player : players.values()) {
                if (!player.alive) continue;
                votingTargetGrid.add(createTargetButton(player, true));
            }
            votingTargetGrid.revalidate();
            votingTargetGrid.repaint();
        }

        if (nightActionButton != null) {
            nightActionButton.setEnabled(
                currentPhase == GamePhase.NIGHT
                && selectedTargetId >= 0
                && !nightActionPending
                && !nightActionLocked
                && localAlive
                && determineActionType() != ActionType.NONE
            );
        }
    }

    private JButton createTargetButton(PlayerRow player, boolean voting) {
        String stateText = player.id == selectedTargetId
            ? "TARGET DIPILIH"
            : (player.id == localPlayerId ? "KAMU" : "Pilih pemain");

        JButton button = new JButton(
            "<html><center><b>#" + String.format("%02d", player.id)
            + "</b><br>" + escapeHtml(player.name)
            + "<br><font size='2'>" + stateText + "</font></center></html>"
        );
        button.setBackground(player.id == selectedTargetId ? new Color(100, 73, 37) : NIGHT_CARD);
        button.setForeground(TEXT);
        button.setFocusPainted(false);
        button.setBorder(new LineBorder(player.id == selectedTargetId ? GOLD : new Color(70, 88, 119),
            player.id == selectedTargetId ? 2 : 1, true));
        button.setPreferredSize(new Dimension(112, 78));

        boolean enabled = voting
            ? localAlive && !dayVotePending && !dayVoteLocked && currentPhase == GamePhase.DAY_VOTING
            : localAlive && !nightActionPending && !nightActionLocked && currentPhase == GamePhase.NIGHT;
        button.setEnabled(enabled);

        button.addActionListener(e -> {
            if (voting) {
                selectDayVoteTarget(player.id);
            } else {
                selectedTargetId = player.id;
                refreshTargetCards();
                showToast("Target dipilih: " + player.name);
            }
        });
        return button;
    }

    private void submitNightAction() {
        if (!localAlive || selectedTargetId < 0 || nightActionPending || nightActionLocked) return;

        ActionType action = determineActionType();
        if (action == ActionType.NONE) {
            showToast("Role kamu tidak memiliki aksi malam.");
            return;
        }

        if (action == ActionType.PROTECT) {
            if (!ConfirmActionDialog.show(this, "Segel Perlindungan",
                    "Pilihan Guardian langsung terkunci dan tidak dapat diubah malam ini. Lanjutkan?")) {
                return;
            }
        }

        nightActionPending = true;
        refreshTargetCards();
        controller.submitNightAction(action, selectedTargetId);
        showToast("Aksi dikirim ke Host. Menunggu validasi...");
    }

    private void selectDayVoteTarget(int targetId) {
        if (!localAlive || dayVotePending || dayVoteLocked || currentPhase != GamePhase.DAY_VOTING) return;

        if (dayVoteInteractions == 0) {
            selectedTargetId = targetId;
            dayVotePending = true;
            refreshTargetCards();
            controller.submitDayVote(targetId);
            showToast("Pilihan sementara dikirim. Pilih sekali lagi untuk mengunci.");
            return;
        }

        if (dayVoteInteractions == 1) {
            selectedTargetId = targetId;
            dayVotePending = true;
            refreshTargetCards();
            controller.submitDayVote(targetId);
            showToast("Mengunci suara...");
        }
    }

    private ActionType determineActionType() {
        switch (localRole) {
            case "WEREWOLF": return ActionType.KILL;
            case "SEER": return ActionType.INSPECT;
            case "GUARDIAN": return ActionType.PROTECT;
            case "HUNTER": return ActionType.MARK;
            case "FRAMER": return ActionType.FRAME;
            default: return ActionType.NONE;
        }
    }

    // =====================================================
    // API PUBLIK UNTUK CLIENTCONTROLLER
    // =====================================================

    public void setLocalPlayerId(int playerId) {
        this.localPlayerId = playerId;
        updateRoster();
        refreshTargetCards();
    }

    public void beginPlayerSnapshot() {
        players.clear();
        updateRoster();
        refreshTargetCards();
    }

    public void updatePlayer(int id, String name, String connection, boolean alive,
                             boolean isHost, String role) {
        PlayerRow row = new PlayerRow(id, name, connection, alive, isHost, role);
        players.put(id, row);

        if (id == localPlayerId) {
            localAlive = alive;
            if (role != null && !"UNKNOWN".equals(role) && !"UNASSIGNED".equals(role)) {
                localRole = role;
            }
            if (!alive) showEliminatedMode();
        }

        updateRoster();
        refreshTargetCards();
        updateChatPermissions();
    }

    public void setPrivateRole(String role, String faction) {
        localRole = role == null ? "" : role;
        localFaction = faction == null ? "" : faction;
        updateRoleInstruction();
        updateChatPermissions();
        refreshTargetCards();

        if (currentPhase == GamePhase.NIGHT) {
            showStage(determineActionType() == ActionType.NONE ? "NIGHT_IDLE" : "NIGHT_ACTION");
        }
    }

    public void updatePhase(String phaseName, int round, int durationSeconds) {
        GamePhase next;
        try {
            next = GamePhase.valueOf(phaseName);
        } catch (IllegalArgumentException ex) {
            showToast("Fase permainan tidak dikenali: " + phaseName);
            return;
        }

        GamePhase oldPhase = currentPhase;
        previousPhase = oldPhase;
        currentPhase = next;
        currentRound = round;
        selectedTargetId = -1;

        if (next == GamePhase.NIGHT) {
            nightActionPending = false;
            nightActionLocked = false;
            dayVoteInteractions = 0;
            dayVotePending = false;
            dayVoteLocked = false;
        } else if (next == GamePhase.DAY_VOTING) {
            dayVoteInteractions = 0;
            dayVotePending = false;
            dayVoteLocked = false;
        }

        phaseTitleLabel.setText(displayPhase(next));
        roundTitleLabel.setText("Ronde " + round);
        roundCountLabel.setText("Ronde: " + round);
        applyTheme(next);

        switch (next) {
            case NIGHT:
                updateRoleInstruction();
                showStage(determineActionType() == ActionType.NONE ? "NIGHT_IDLE" : "NIGHT_ACTION");
                break;
            case DAWN:
                showStage("DAWN");
                break;
            case DAY_DISCUSSION:
                showStage("DAY_DISCUSSION");
                if (oldPhase == GamePhase.DAWN) showDawnResolution();
                break;
            case DAY_VOTING:
                showStage("DAY_VOTING");
                break;
            case FINISHED:
                showStage("FINISHED");
                break;
            default:
                showStage("WAITING");
                break;
        }

        startDisplayTimer(durationSeconds);
        updateChatPermissions();
        refreshTargetCards();
    }

    public void updateActionResult(boolean accepted, String message) {
        nightActionPending = false;
        if (accepted) {
            nightActionLocked = true;
            showToast(message == null ? "Aksi diterima Host." : message);
        } else {
            showToast(message == null ? "Aksi ditolak Host." : message);
        }
        refreshTargetCards();
    }

    public void updateVoteResult(boolean accepted, String message) {
        dayVotePending = false;
        if (accepted) {
            dayVoteInteractions++;
            if (dayVoteInteractions >= 2) {
                dayVoteLocked = true;
                showToast("Suara berhasil dikunci.");
            } else {
                showToast("Pilihan sementara tersimpan. Pilih sekali lagi untuk mengunci.");
            }
        } else {
            showToast(message == null ? "Voting ditolak Host." : message);
        }
        refreshTargetCards();
    }

    public void appendChatMessage(ChatChannel channel, String sender, String content) {
        JTextArea area = chatAreas.get(channel);
        if (area == null) return;
        area.append(sender + ": " + content + "\n");
        area.setCaretPosition(area.getDocument().getLength());
        if (channel == ChatChannel.SYSTEM_LOG) {
            systemLog.add(sender + ": " + content);
        }
    }

    public void showPrivateNotice(String message) {
        showToast(message);
    }

    public void showElimination(int playerId, String cause, boolean blocked, String roleName) {
        PlayerRow player = players.get(playerId);
        String name = player == null ? ("Pemain #" + playerId) : player.name;

        if (blocked) {
            showToast("Serangan terhadap " + name + " berhasil diblokir Guardian.");
            return;
        }

        if (player != null) {
            player.alive = false;
            player.role = roleName == null ? "UNKNOWN" : roleName;
        }

        updateRoster();
        refreshTargetCards();
        appendChatMessage(ChatChannel.SYSTEM_LOG, "KRONIK", name + " gugur. Role: " + displayRole(roleName));

        if (currentPhase == GamePhase.DAWN) {
            dawnEvents.add(name + " gugur. Role: " + displayRole(roleName) + " (" + cause + ")");
        }

        if (playerId == localPlayerId) {
            localAlive = false;
            showEliminatedMode();
        }
    }

    public void addFinalRole(int playerId, String name, String roleName, String faction) {
        finalRoles.add("#" + playerId + " " + name + " — " + displayRole(roleName) + " (" + faction + ")");
    }

    public void showMatchResult(String winner, String outcome) {
        if (displayTimer != null) displayTimer.stop();
        currentPhase = GamePhase.FINISHED;
        phaseTitleLabel.setText("Pertandingan Selesai");
        showStage("FINISHED");
        updateChatPermissions();

        String title;
        if ("HERO_WIN".equals(outcome)) title = "Kemenangan Hero";
        else if ("VILLAIN_WIN".equals(outcome)) title = "Kemenangan Villain";
        else title = "Pertandingan Seri";

        String winnerText = winner == null || "NONE".equals(winner) ? "Tidak ada faksi pemenang" : winner;
        RoleRevealResultDialog.show(this, title, winnerText, finalRoles);
    }

    public void showStatus(String message) {
        showToast(message);
    }

    // =====================================================
    // HELPER TAMPILAN
    // =====================================================

    private void updateRoleInstruction() {
        if (roleLabel == null || instructionLabel == null) return;
        roleLabel.setText("Role: " + displayRole(localRole) + " | Faksi: " + localFaction);

        String instruction;
        switch (localRole) {
            case "WEREWOLF": instruction = "Pilih satu target untuk voting cakaran bersama Werewolf lain."; break;
            case "SEER": instruction = "Pilih satu pemain hidup untuk diperiksa. Hasil dikirim secara privat."; break;
            case "GUARDIAN": instruction = "Pilih satu pemain hidup untuk dilindungi malam ini."; break;
            case "HUNTER": instruction = "Tandai satu pemain hidup sebagai target jika kamu tereliminasi."; break;
            case "FRAMER": instruction = "Tandai satu pemain hidup agar hasil investigasi Seer terpengaruh."; break;
            default: instruction = "Kamu tidak memiliki aksi malam."; break;
        }
        instructionLabel.setText(instruction);
    }

    private void showStage(String key) {
        stageLayout.show(stageCards, key);
        stageCards.revalidate();
        stageCards.repaint();
    }

    private void applyTheme(GamePhase phase) {
        boolean day = phase == GamePhase.DAWN
            || phase == GamePhase.DAY_DISCUSSION
            || phase == GamePhase.DAY_VOTING;

        Color bg = day ? DAY_BG : NIGHT_BG;
        setBackground(bg);
        stageCards.setBackground(bg);
        repaint();
    }

    private void startDisplayTimer(int seconds) {
        if (displayTimer != null) displayTimer.stop();
        remainingSeconds = Math.max(0, seconds);
        updateTimerLabel();

        if (seconds <= 0) return;

        displayTimer = new Timer(1000, e -> {
            if (remainingSeconds > 0) {
                remainingSeconds--;
                updateTimerLabel();
            } else {
                displayTimer.stop();
            }
        });
        displayTimer.start();
    }

    private void updateTimerLabel() {
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        timerLabel.setText(String.format("%02d:%02d", minutes, seconds));
    }

    private void showDawnResolution() {
        DawnResolutionDialog.show(this, new ArrayList<>(dawnEvents));
        dawnEvents.clear();
    }

    private void showEliminatedMode() {
        localAlive = false;
        nightActionLocked = true;
        nightActionPending = false;
        dayVoteLocked = true;
        dayVotePending = false;
        updateChatPermissions();
        chatTabs.setSelectedIndex(2);
        showToast("Kamu telah gugur. Aksi dan voting dinonaktifkan. Ghost Chat tetap tersedia.");
        refreshTargetCards();
    }

    private void openFullLog() {
        JTextArea logArea = chatAreas.get(ChatChannel.SYSTEM_LOG);
        FullGameLogDialog.show(this, logArea == null ? "" : logArea.getText());
    }

    private void showToast(String message) {
        if (toastLabel == null) return;
        toastLabel.setText(message == null ? "" : message);
        toastLabel.setVisible(true);

        if (toastTimer != null) toastTimer.stop();
        toastTimer = new Timer(3000, e -> {
            toastLabel.setVisible(false);
            toastTimer.stop();
        });
        toastTimer.setRepeats(false);
        toastTimer.start();
    }

    private int countAlive() {
        int total = 0;
        for (PlayerRow player : players.values()) if (player.alive) total++;
        return total;
    }


    /** Memuat avatar dari folder resources/avatars; jika tidak ditemukan, UI memakai inisial pemain. */
    private static ImageIcon loadAvatar(PlayerRow player, int size) {
        if (player == null) return null;

        String role = player.role == null ? "UNKNOWN" : player.role;
        String path = null;

        if (player.id == -1 || "UNKNOWN".equals(role) || "UNASSIGNED".equals(role)) {
            int avatarNumber = Math.abs(player.id - 1) % 12 + 1;
            path = String.format("resources/avatars/villagers/villager_%02d.png", avatarNumber);
        } else {
            switch (role) {
                case "WEREWOLF": path = "resources/avatars/roles/werewolf.png"; break;
                case "SEER": path = "resources/avatars/roles/seer.png"; break;
                case "GUARDIAN": path = "resources/avatars/roles/guardian.png"; break;
                case "HUNTER": path = "resources/avatars/roles/hunter.png"; break;
                case "FRAMER":
                case "PENYESAT": path = "resources/avatars/roles/framer.png"; break;
                case "VILLAGER": {
                    int avatarNumber = Math.abs(player.id - 1) % 12 + 1;
                    path = String.format("resources/avatars/villagers/villager_%02d.png", avatarNumber);
                    break;
                }
                default:
                    path = "resources/avatars/villagers/villager_01.png";
                    break;
            }
        }

        File file = new File(path);
        if (!file.exists()) return null;

        ImageIcon original = new ImageIcon(path);
        Image scaled = original.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    private static JPanel cardPanel(Color color) {
        JPanel panel = new JPanel();
        panel.setBackground(color);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(58, 77, 109), 1, true),
            new EmptyBorder(8, 8, 8, 8)
        ));
        return panel;
    }

    private static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Georgia", Font.BOLD, 18));
        return label;
    }

    private static JLabel bodyLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        return label;
    }

    private static void styleButton(JButton button, Color bg, Color fg) {
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(9, 13, 9, 13));
    }

    private static void styleToggle(JToggleButton button) {
        button.setBackground(NIGHT_CARD);
        button.setForeground(TEXT);
        button.setFocusPainted(false);
    }

    private static String displayRole(String role) {
        if (role == null || role.isEmpty()) return "Peran Tersembunyi";
        switch (role) {
            case "WEREWOLF": return "Werewolf";
            case "VILLAGER": return "Warga Desa";
            case "SEER": return "Seer";
            case "GUARDIAN": return "Guardian";
            case "HUNTER": return "Hunter";
            case "FRAMER":
            case "PENYESAT": return "Penyesat";
            default: return role;
        }
    }

    private static String displayPhase(GamePhase phase) {
        switch (phase) {
            case NIGHT: return "Malam Menyelimuti Desa";
            case DAWN: return "Fajar Menyingsing";
            case DAY_DISCUSSION: return "Sidang Desa";
            case DAY_VOTING: return "Voting Siang";
            case FINISHED: return "Pertandingan Selesai";
            default: return "Menunggu Pertandingan";
        }
    }

    private static String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static class PlayerRow {
        private final int id;
        private final String name;
        private final String connection;
        private boolean alive;
        private final boolean host;
        private String role;

        private PlayerRow(int id, String name, String connection, boolean alive, boolean host, String role) {
            this.id = id;
            this.name = name == null ? "Pemain" : name;
            this.connection = connection == null ? "DISCONNECTED" : connection;
            this.alive = alive;
            this.host = host;
            this.role = role == null ? "UNKNOWN" : role;
        }
    }

    private static class RosterRenderer extends JPanel implements ListCellRenderer<PlayerRow> {
        private final JLabel avatar = new JLabel("", SwingConstants.CENTER);
        private final JLabel name = new JLabel();
        private final JLabel status = new JLabel();

        private RosterRenderer() {
            setLayout(new BorderLayout(8, 3));
            setBorder(new EmptyBorder(6, 8, 6, 8));
            avatar.setPreferredSize(new Dimension(36, 36));
            avatar.setOpaque(true);
            avatar.setBackground(new Color(64, 94, 145));
            avatar.setForeground(Color.WHITE);
            add(avatar, BorderLayout.WEST);

            JPanel labels = new JPanel();
            labels.setOpaque(false);
            labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
            name.setForeground(TEXT);
            name.setFont(new Font("SansSerif", Font.BOLD, 12));
            status.setForeground(MUTED);
            status.setFont(new Font("SansSerif", Font.PLAIN, 10));
            labels.add(name);
            labels.add(Box.createVerticalStrut(3));
            labels.add(status);
            add(labels, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends PlayerRow> list, PlayerRow value,
                                                       int index, boolean selected, boolean focus) {
            ImageIcon avatarIcon = loadAvatar(value, 36);
            avatar.setIcon(avatarIcon);
            avatar.setText(avatarIcon == null
                ? (value.name.isEmpty() ? "?" : value.name.substring(0, 1).toUpperCase())
                : "");
            name.setText(String.format("#%02d %s%s", value.id, value.name, value.host ? " [HOST]" : ""));
            String role = value.id == -1 ? "" : (value.alive ? "Peran Tersembunyi" : displayRole(value.role));
            status.setText((value.alive ? "Hidup" : "Gugur") + " • " + value.connection + " • " + role);
            setBackground(selected ? new Color(57, 78, 121) : NIGHT_CARD);
            return this;
        }
    }
}
```

## `src/view/dialog/ConfirmActionDialog.java`

Dialog konfirmasi aksi penting.

```java
package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Dialog konfirmasi sederhana, tanpa dependensi library tambahan. */
public final class ConfirmActionDialog extends JDialog {

    private boolean confirmed;

    private ConfirmActionDialog(Window owner, String title, String message) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        this.confirmed = false;

        JPanel content = new JPanel();
        content.setBackground(new Color(23, 37, 65));
        content.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 177, 83), 2),
            new EmptyBorder(18, 20, 18, 20)
        ));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(new Color(230, 177, 83));
        titleLabel.setFont(new Font("Georgia", Font.BOLD, 20));

        JLabel messageLabel = new JLabel("<html><div style='width:300px'>" + message + "</div></html>");
        messageLabel.setForeground(Color.WHITE);
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JButton cancelButton = new JButton("Kembali");
        JButton confirmButton = new JButton("Ya, Lanjutkan");
        style(cancelButton);
        style(confirmButton);

        cancelButton.addActionListener(e -> dispose());
        confirmButton.addActionListener(e -> {
            confirmed = true;
            dispose();
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(confirmButton);

        content.add(titleLabel);
        content.add(Box.createVerticalStrut(12));
        content.add(messageLabel);
        content.add(Box.createVerticalStrut(18));
        content.add(buttons);

        setUndecorated(true);
        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }

    public static boolean show(Component parent, String title, String message) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        ConfirmActionDialog dialog = new ConfirmActionDialog(owner, title, message);
        dialog.setVisible(true);
        return dialog.confirmed;
    }

    private static void style(JButton button) {
        button.setBackground(new Color(47, 66, 103));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(8, 12, 8, 12));
    }
}
```

## `src/view/dialog/CreateJoinRoomDialog.java`

Dialog input kode untuk bergabung ke room.

```java
package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Dialog untuk memasukkan kode room. Koneksi IP/port dilakukan sebelum masuk Lobby. */
public final class CreateJoinRoomDialog extends JDialog {

    private String roomCode;
    private final JTextField codeField;
    private final JLabel errorLabel;

    private CreateJoinRoomDialog(Window owner) {
        super(owner, "Gabung Room", Dialog.ModalityType.APPLICATION_MODAL);
        roomCode = null;

        JPanel panel = new JPanel();
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Gerbang Desa");
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 21));

        JLabel description = new JLabel("Masukkan kode room dari Host.");
        description.setForeground(Color.WHITE);

        codeField = new JTextField(12);
        errorLabel = new JLabel(" ");
        errorLabel.setForeground(new Color(235, 115, 115));
        errorLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        codeField.setFont(new Font("Monospaced", Font.BOLD, 18));
        codeField.setHorizontalAlignment(JTextField.CENTER);

        JButton cancel = new JButton("Batal");
        JButton join = new JButton("Gabung");

        cancel.addActionListener(e -> dispose());
        join.addActionListener(e -> {
            String value = codeField.getText().trim();
            if (value.length() != 6 || !value.matches("\\d{6}")) {
                errorLabel.setText("Kode room harus terdiri dari 6 angka.");
                return;
            }
            roomCode = value;
            dispose();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(join);

        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(description);
        panel.add(Box.createVerticalStrut(12));
        panel.add(codeField);
        panel.add(errorLabel);
        panel.add(Box.createVerticalStrut(12));
        panel.add(actions);

        setUndecorated(true);
        setContentPane(panel);
        pack();
        setLocationRelativeTo(owner);
    }

    public static String askRoomCode(Component parent) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        CreateJoinRoomDialog dialog = new CreateJoinRoomDialog(owner);
        dialog.setVisible(true);
        return dialog.roomCode;
    }
}
```

## `src/view/dialog/DawnResolutionDialog.java`

Dialog hasil resolusi malam saat fajar.

```java
package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** Menampilkan ringkasan hasil resolusi malam. */
public final class DawnResolutionDialog extends JDialog {

    private DawnResolutionDialog(Window owner, List<String> events) {
        super(owner, "Fajar Menyingsing", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(35, 30, 27));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Fajar Menyingsing", SwingConstants.CENTER);
        title.setForeground(new Color(242, 190, 105));
        title.setFont(new Font("Georgia", Font.BOLD, 25));

        JTextArea details = new JTextArea();
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setBackground(new Color(55, 43, 35));
        details.setForeground(new Color(255, 244, 221));
        details.setFont(new Font("SansSerif", Font.PLAIN, 13));
        details.setBorder(new EmptyBorder(12, 12, 12, 12));

        if (events == null || events.isEmpty()) {
            details.setText("Malam berlalu tanpa ada warga yang tereliminasi.");
        } else {
            StringBuilder text = new StringBuilder();
            for (String event : events) {
                text.append("• ").append(event).append("\n\n");
            }
            details.setText(text.toString());
        }

        JButton close = new JButton("Lanjut ke Diskusi Desa");
        close.addActionListener(e -> dispose());

        panel.add(title, BorderLayout.NORTH);
        panel.add(new JScrollPane(details), BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setContentPane(panel);
        setSize(480, 340);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, List<String> events) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        DawnResolutionDialog dialog = new DawnResolutionDialog(owner, events);
        dialog.setVisible(true);
    }
}
```

## `src/view/dialog/FullGameLogDialog.java`

Dialog kronik read-only.

```java
package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Kronik Desa: hanya menampilkan catatan, tidak menerima input. */
public final class FullGameLogDialog extends JDialog {

    private FullGameLogDialog(Window owner, String logText) {
        super(owner, "Kronik Desa", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("Kronik Desa");
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 22));

        JTextArea area = new JTextArea(logText == null ? "Belum ada catatan." : logText);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(new Color(31, 48, 80));
        area.setForeground(Color.WHITE);
        area.setFont(new Font("SansSerif", Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton close = new JButton("Tutup");
        close.addActionListener(e -> dispose());

        panel.add(title, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setContentPane(panel);
        setSize(560, 430);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, String logText) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        FullGameLogDialog dialog = new FullGameLogDialog(owner, logText);
        dialog.setVisible(true);
    }
}
```

## `src/view/dialog/RoleRevealResultDialog.java`

Dialog hasil akhir dan pengungkapan role.

```java
package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** Layar hasil akhir dan pengungkapan role setelah pertandingan selesai. */
public final class RoleRevealResultDialog extends JDialog {

    private RoleRevealResultDialog(Window owner, String outcome, String winner, List<String> roleRows) {
        super(owner, "Hasil Pertandingan", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel(outcome, SwingConstants.CENTER);
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 24));

        JLabel winnerLabel = new JLabel("Pemenang: " + winner, SwingConstants.CENTER);
        winnerLabel.setForeground(Color.WHITE);
        winnerLabel.setFont(new Font("SansSerif", Font.BOLD, 14));

        JTextArea roles = new JTextArea();
        roles.setEditable(false);
        roles.setBackground(new Color(31, 48, 80));
        roles.setForeground(Color.WHITE);
        roles.setFont(new Font("SansSerif", Font.PLAIN, 13));
        roles.setBorder(new EmptyBorder(10, 10, 10, 10));

        if (roleRows == null || roleRows.isEmpty()) {
            roles.setText("Pengungkapan role belum diterima dari Host.");
        } else {
            StringBuilder text = new StringBuilder("Pengungkapan Role\n\n");
            for (String row : roleRows) {
                text.append("• ").append(row).append("\n");
            }
            roles.setText(text.toString());
        }

        JButton close = new JButton("Kembali ke Lobby");
        close.addActionListener(e -> dispose());

        JPanel header = new JPanel(new GridLayout(2, 1, 4, 4));
        header.setOpaque(false);
        header.add(title);
        header.add(winnerLabel);

        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(roles), BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setContentPane(panel);
        setSize(520, 460);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, String outcome, String winner, List<String> roleRows) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        RoleRevealResultDialog dialog = new RoleRevealResultDialog(owner, outcome, winner, roleRows);
        dialog.setVisible(true);
    }
}
```

## Perubahan pada `GameServer.java` untuk pengungkapan role akhir

Tambahkan `ROLE_REVEAL` pada `MessageType` (sudah tersedia di enum di atas), kemudian ganti method `onMatchFinished()` yang lama dengan method berikut. Dengan begitu, semua role dikirim **setelah** permainan selesai, bukan selama permainan.

```java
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
```

**Import GameServer:** `model.GameState`, `model.Player`, `model.roles.Role`, `model.Room`, `model.MatchResult`, `network.NetworkMessage`, `network.MessageType`.

## Integrasi dengan MainFrame dan LoginPanel (milik Anggota 1)

Gunakan satu `ClientController` untuk LoginPanel, LobbyPanel, dan GamePanel. Jangan membuat koneksi client kedua untuk pemain yang sama. Contoh setelah controller siap:

```java
ClientController clientController = /* ClientController yang sudah terhubung ke Host */;

LobbyPanel lobbyPanel = new LobbyPanel(clientController);
GamePanel gamePanel = new GamePanel(clientController);

// LoginPanel milik Anggota 1 menerima hasil login melalui callback ini.
clientController.setAuthListener(new ClientController.AuthListener() {
    @Override
    public void onAuthSuccess(int playerId, String username) {
        // Arahkan MainFrame ke LobbyPanel.
    }

    @Override
    public void onAuthFailure(String reason) {
        // Tampilkan pesan di LoginPanel.
    }
});

// Pindah ke GamePanel ketika Host memulai match dan fase NIGHT diterima.
clientController.setOnMatchStarted(() -> {
    // Contoh: cardLayout.show(mainContainer, "GAME");
});

lobbyPanel.setServerAddress("192.168.1.10:5000"); // opsional
```

Host menjalankan `HostController.startServer(port)` terlebih dahulu dan menghubungkan dirinya melalui `127.0.0.1`. Client lain menghubungkan `GameClient` ke IP Host sebelum login. Detail koneksi tersebut berada di alur MainFrame/Login Anggota 1.

## Fitur wireframe awal yang sengaja tidak dipakai pada MVP

- Tambah Bot/Bot filler: dihapus sesuai keputusan kelompok.
- Ready/Batalkan Ready: tidak dipakai karena belum disepakati di PRD dan belum ada kontrak state pada Player/Room.
- Kapasitas 16–24 pemain: disesuaikan menjadi 6–12.
- Lobby free chat: tidak dibuat; Lobby hanya menampilkan kronik aktivitas read-only.
- Stats/Leaderboard dialog: tetap menjadi integrasi Anggota 1 karena membutuhkan `PlayerStatistics` dan `StatisticsDao`.
- GlassPane, custom scrollbar, gradien kompleks, dan animasi: tidak wajib. UI menggunakan Swing inti dan aset avatar yang sudah tersedia di `resources/avatars`.

## Catatan pengujian

- `LobbyPanel` dan `GamePanel` adalah JPanel; keduanya tidak membuat JFrame sendiri. MainFrame tetap milik Anggota 1.
- Server mengirim `ROOM_UPDATED` lalu beberapa `PLAYER_INFO` untuk snapshot roster.
- Format `PLAYER_INFO`: `id, displayName, connectionStatus, alive, isHost, roleName`; role pemain hidup selain penerima harus `UNKNOWN`.
- Format `PHASE_CHANGED`: `phaseName, roundNumber, durationSeconds` pada fields pesan; `matchId` dan `phaseId` di header.
- Format `CHAT_MESSAGE`: `messageId, senderName, channel, content, sentAt`.
- Format `PLAYER_ELIMINATED`: `playerId, cause, blocked, roleName`.
- Format `ROLE_REVEAL`: `playerId, displayName, roleType, faction`, hanya dikirim setelah pertandingan selesai.
- GamePanel tidak menentukan hasil voting, eliminasi, investigasi, atau kemenangan. Semua keputusan tetap berada di GameEngine Host.
- Kode View dan Controller telah diuji kompilasi terhadap stub API model/network yang sesuai kontrak. Kompilasi penuh project tetap memerlukan file asli Anggota 1, Anggota 3, dan implementasi network kalian.
