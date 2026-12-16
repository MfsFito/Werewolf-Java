// TIO

package view.page;

import controller.ClientController;
import view.PlayerViewData;
import view.UiTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.dialog.ConfirmActionDialog;
import view.dialog.CreateJoinRoomDialog;

/**
 * Tampilan lobby. Tidak mengatur aturan room; semua perubahan dikirim ke server
 * melalui ClientController dan divalidasi oleh RoomService.
 */
public class LobbyPanel extends JPanel {

    private static final String ACTIVITY_PLACEHOLDER =
        "Belum ada aktivitas.\n\nBuat room atau gabung ke room teman untuk memulai.";

    private final ClientController controller;
    private final DefaultListModel<PlayerViewData> playerListModel = new DefaultListModel<>();
    private final JList<PlayerViewData> playerList = new JList<>(playerListModel);
    private final JTextArea activityArea = new JTextArea();

    private final JLabel roomNameLabel = new JLabel("Balai Desa");
    private final JLabel roomCodeLabel = new JLabel("Kode Room: -");
    private final JLabel serverAddressLabel = new JLabel("Server: belum terhubung");
    private final JLabel roomStatusLabel = new JLabel("BELUM MEMILIKI ROOM");
    private final JLabel playerCountLabel = new JLabel("0 / 12 pemain");
    private final JLabel statusLabel = new JLabel("Buat room atau gabung menggunakan kode dari Host.");

    private final JButton createRoomButton = new JButton("Buat Room");
    private final JButton joinRoomButton = new JButton("Gabung Room");
    private final JButton copyCodeButton = new JButton("Salin Kode");
    private final JButton removePlayerButton = new JButton("Keluarkan Pemain");
    private final JButton startMatchButton = new JButton("Mulai Pertandingan");
    private final JButton logoutButton = new JButton("Keluar");

    private int selectedPlayerId = -1;
    private boolean hasActivity;
    private Runnable onLogout;

    public LobbyPanel(ClientController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("ClientController tidak boleh null.");
        }

        this.controller = controller;
        controller.setLobbyPanel(this);

        buildUI();
        updateControls();
    }

    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    private void buildUI() {
        setLayout(new BorderLayout(14, 14));
        setBackground(UiTheme.NIGHT_BG);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBackground(UiTheme.NIGHT_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(14, 16, 14, 16)
        ));

        roomNameLabel.setFont(new Font("Georgia", Font.BOLD, 24));
        roomNameLabel.setForeground(UiTheme.TEXT);
        roomCodeLabel.setForeground(UiTheme.GOLD);
        roomCodeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        serverAddressLabel.setForeground(UiTheme.MUTED);
        serverAddressLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(roomNameLabel);
        left.add(Box.createVerticalStrut(5));
        left.add(roomCodeLabel);
        left.add(serverAddressLabel);

        roomStatusLabel.setForeground(UiTheme.GOLD);
        roomStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        playerCountLabel.setForeground(UiTheme.GREEN);
        playerCountLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        right.add(roomStatusLabel);
        right.add(playerCountLabel);
        UiTheme.styleButton(copyCodeButton, UiTheme.NIGHT_CARD, UiTheme.TEXT);
        UiTheme.styleButton(logoutButton, new Color(92, 49, 58), Color.WHITE);
        right.add(copyCodeButton);
        right.add(logoutButton);

        header.add(left, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);

        copyCodeButton.addActionListener(e -> copyRoomCode());
        logoutButton.addActionListener(e -> {
            if (onLogout != null) {
                onLogout.run();
            }
        });
        return header;
    }

    private JSplitPane buildCenter() {
        JPanel playersPanel = new JPanel(new BorderLayout(8, 8));
        playersPanel.setBackground(UiTheme.NIGHT_PANEL);
        playersPanel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(13, 13, 13, 13)
        ));
        playersPanel.add(UiTheme.heading("Warga di Balai Desa"), BorderLayout.NORTH);

        playerList.setBackground(UiTheme.NIGHT_CARD);
        playerList.setForeground(UiTheme.TEXT);
        playerList.setSelectionBackground(new Color(67, 88, 132));
        playerList.setSelectionForeground(Color.WHITE);
        playerList.setFixedCellHeight(58);
        playerList.setCellRenderer(new PlayerListRenderer());
        playersPanel.add(new JScrollPane(playerList), BorderLayout.CENTER);

        JPanel activityPanel = new JPanel(new BorderLayout(8, 8));
        activityPanel.setBackground(UiTheme.NIGHT_PANEL);
        activityPanel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(13, 13, 13, 13)
        ));
        activityPanel.add(UiTheme.heading("Kronik Balai Desa"), BorderLayout.NORTH);

        activityArea.setEditable(false);
        activityArea.setLineWrap(true);
        activityArea.setWrapStyleWord(true);
        activityArea.setBackground(UiTheme.NIGHT_CARD);
        activityArea.setForeground(UiTheme.MUTED);
        activityArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        activityArea.setText(ACTIVITY_PLACEHOLDER);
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

        UiTheme.styleButton(createRoomButton, new Color(55, 91, 166), Color.WHITE);
        UiTheme.styleButton(joinRoomButton, new Color(55, 91, 166), Color.WHITE);
        UiTheme.styleButton(removePlayerButton, new Color(119, 53, 61), Color.WHITE);
        UiTheme.styleButton(startMatchButton, new Color(111, 77, 177), Color.WHITE);

        roomActions.add(createRoomButton);
        roomActions.add(joinRoomButton);

        JPanel hostActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        hostActions.setOpaque(false);
        hostActions.add(removePlayerButton);
        hostActions.add(startMatchButton);

        statusLabel.setForeground(UiTheme.MUTED);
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
                PlayerViewData selected = playerList.getSelectedValue();
                selectedPlayerId = selected == null ? -1 : selected.getId();
                updateControls();
            }
        });

        return footer;
    }

    private void createRoom() {
        if (!ConfirmActionDialog.show(this, "Buat Room", "Buat room baru untuk memulai permainan?")) {
            return;
        }
        controller.createRoom();
    }

    private void joinRoom() {
        String code = CreateJoinRoomDialog.askRoomCode(this);
        if (code == null || code.trim().isEmpty()) {
            return;
        }
        String trimmed = code.trim();
        if (!controller.isValidRoomCode(trimmed)) {
            showStatus("Kode room harus terdiri dari 6 angka.");
            return;
        }
        controller.joinRoom(trimmed);
    }

    private void removeSelectedPlayer() {
        if (!controller.isLocalHost() || selectedPlayerId < 0 || selectedPlayerId == controller.getPlayerId()) {
            showStatus("Pilih pemain lain. Hanya Host yang dapat mengeluarkan pemain.");
            return;
        }

        PlayerViewData selected = controller.findPlayerById(selectedPlayerId);
        String name = selected == null ? "pemain ini" : selected.getName();

        if (ConfirmActionDialog.show(this, "Keluarkan Pemain", "Keluarkan " + name + " dari room?")) {
            controller.removePlayer(selectedPlayerId);
        }
    }

    private void startMatch() {
        if (!controller.isLocalHost()) {
            showStatus("Hanya Host yang dapat memulai pertandingan.");
            return;
        }
        if (!controller.canStartMatch()) {
            showStatus("Minimal 6 pemain harus terhubung dan aktif sebelum pertandingan dimulai.");
            return;
        }
        if (ConfirmActionDialog.show(this, "Mulai Pertandingan", "Semua pemain sudah siap. Mulai pertandingan?")) {
            controller.startMatch();
        }
    }

    private void copyRoomCode() {
        String code = controller.getRoomCode();
        if (code == null || code.isEmpty()) {
            showStatus("Belum ada kode room untuk disalin.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
            new java.awt.datatransfer.StringSelection(code), null
        );
        showStatus("Kode room berhasil disalin.");
    }

    // ---------- API yang dipanggil ClientController ----------

    public void setLocalPlayerId(int playerId) {
        updateControls();
    }

    public void setServerAddress(String address) {
        serverAddressLabel.setText("Server: " + (address == null ? "belum diketahui" : address));
    }

    public void setRoomInfo(String roomCode, String status, int playerCount, int maxPlayers) {
        String code = roomCode == null ? "" : roomCode;
        String safeStatus = status == null ? "CLOSED" : status;
        int safeMax = maxPlayers > 0 ? maxPlayers : controller.getMaxPlayers();

        roomNameLabel.setText(code.isEmpty() ? "Balai Desa" : "Desa Hollow Night");
        roomCodeLabel.setText("Kode Room: " + (code.isEmpty() ? "-" : code));
        roomStatusLabel.setText(safeStatus);
        playerCountLabel.setText(playerCount + " / " + safeMax + " pemain");
        updateControls();
    }

    public void beginPlayerSnapshot() {
        playerListModel.clear();
        updateControls();
    }

    public void refreshPlayers(ArrayList<PlayerViewData> players) {
        int previousSelection = selectedPlayerId;
        playerListModel.clear();
        int restoreIndex = -1;

        for (int i = 0; i < players.size(); i++) {
            PlayerViewData row = players.get(i);
            playerListModel.addElement(row);
            if (row.getId() == previousSelection) {
                restoreIndex = i;
            }
        }

        if (restoreIndex >= 0) {
            playerList.setSelectedIndex(restoreIndex);
            selectedPlayerId = previousSelection;
        } else {
            selectedPlayerId = -1;
        }
        updateControls();
    }

    public void appendSystemLog(String message) {
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        if (!hasActivity) {
            activityArea.setText(message);
            hasActivity = true;
        } else {
            activityArea.append("\n" + message);
        }
        activityArea.setCaretPosition(activityArea.getDocument().getLength());
    }

    public void showStatus(String message) {
        statusLabel.setText(message == null ? "" : message);
    }

    public void clearRoom() {
        selectedPlayerId = -1;
        hasActivity = false;
        playerListModel.clear();
        activityArea.setText(ACTIVITY_PLACEHOLDER);
        roomNameLabel.setText("Balai Desa");
        roomCodeLabel.setText("Kode Room: -");
        roomStatusLabel.setText("BELUM MEMILIKI ROOM");
        playerCountLabel.setText("0 / " + controller.getMaxPlayers() + " pemain");
        updateControls();
    }

    // ---------- Helper ----------

    private void updateControls() {
        String code = controller.getRoomCode();
        String status = controller.getRoomStatus();
        boolean waiting = "WAITING".equals(status);
        boolean hasRoom = code != null && !code.isEmpty();
        boolean host = controller.isLocalHost() && waiting && hasRoom;

        createRoomButton.setEnabled(!hasRoom);
        joinRoomButton.setEnabled(!hasRoom);
        copyCodeButton.setEnabled(hasRoom);
        removePlayerButton.setEnabled(host && selectedPlayerId >= 0 && selectedPlayerId != controller.getPlayerId());
        startMatchButton.setEnabled(controller.canStartMatch());
    }

    private class PlayerListRenderer extends JPanel implements ListCellRenderer<PlayerViewData> {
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
            name.setForeground(UiTheme.TEXT);
            name.setFont(new Font("SansSerif", Font.BOLD, 13));
            details.setForeground(UiTheme.MUTED);
            details.setFont(new Font("SansSerif", Font.PLAIN, 11));
            text.add(name);
            text.add(Box.createVerticalStrut(3));
            text.add(details);
            add(text, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends PlayerViewData> list,
                PlayerViewData value,
                int index,
                boolean selected,
                boolean focus
        ) {
            if (value == null) {
                name.setText("");
                details.setText("");
                avatar.setIcon(null);
                avatar.setText("");
                return this;
            }

            ImageIcon icon = UiTheme.loadVillagerAvatar(value.getId());
            avatar.setIcon(icon);
            avatar.setText(icon == null
                ? (value.getName().isEmpty() ? "?" : value.getName().substring(0, 1).toUpperCase())
                : "");
            name.setText(String.format("#%02d  %s%s", value.getId(), value.getName(), value.isHost() ? "  [HOST]" : ""));
            String roleText = value.isAlive() ? "Peran Tersembunyi" : controller.displayRoleName(value.getRole());
            details.setText((value.isAlive() ? "Hidup" : "Gugur") + " | " + value.getConnection() + " | " + roleText);
            setBackground(selected ? new Color(56, 75, 115) : UiTheme.NIGHT_CARD);
            return this;
        }
    }
}
