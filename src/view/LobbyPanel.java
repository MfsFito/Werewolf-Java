// TIO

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