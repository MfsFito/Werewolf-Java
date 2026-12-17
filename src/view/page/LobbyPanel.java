package view.page;

import controller.ClientController;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.PlayerViewData;
import view.UiTheme;
import view.dialog.ConfirmActionDialog;
import view.dialog.PlayerProfileDialog;

/**
 * Lobby multiplayer Werewolf.
 * Seluruh perubahan tampilan dijalankan di EDT; komunikasi tetap melalui ClientController.
 */
public class LobbyPanel extends JPanel {

    private static final int COUNTDOWN_SECONDS = 5;

    private final ClientController controller;
    private final Map<Integer, PlayerViewData> players = new LinkedHashMap<>();
    private final Set<Integer> selectedPlayerIds = new LinkedHashSet<>();

    private final LobbyBackgroundPanel backgroundPanel;
    private final JPanel playerGrid = new JPanel(new GridBagLayout());
    private final JTextArea chatArea = new JTextArea();
    private final JTextField chatInput = new JTextField();

    private final JLabel roomCodeLabel = new JLabel("ROOM: -");
    private final JLabel playerCountLabel = new JLabel("0 / 12 PEMAIN");
    private final JLabel serverAddressLabel = new JLabel("Server belum terhubung");
    private final JLabel roomStatusLabel = new JLabel("MENUNGGU PEMAIN");
    private final JLabel selectedInfoLabel = new JLabel("Belum ada pemain dipilih");
    private final JLabel statusLabel = new JLabel("Buat room atau gabung ke room teman.");

    private final JButton copyCodeButton = new JButton("Salin Kode");
    private final JButton exitButton = new JButton("Keluar Room");
    private final JButton viewProfileButton = new JButton("Lihat Profil");
    private final JButton kickButton = new JButton("Keluarkan Pemain");
    private final JButton startButton = new JButton("Mulai Pertandingan");
    private final JButton sendChatButton = new JButton("Kirim");

    private int localPlayerId = -1;
    private int maxPlayers = 12;
    private int serverPlayerCount;
    private String roomCode = "";
    private String roomStatus = "CLOSED";
    private String serverAddress = "";

    private boolean startCountdownActive;
    private int countdownRemaining;
    private Timer countdownTimer;
    private Runnable onLogout;

    public LobbyPanel(ClientController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("ClientController tidak boleh null.");
        }
        this.controller = controller;
        this.localPlayerId = controller.getPlayerId();
        this.backgroundPanel = new LobbyBackgroundPanel();

        setLayout(new BorderLayout());
        setOpaque(false);
        backgroundPanel.setLayout(new BorderLayout(12, 12));
        backgroundPanel.setBorder(new EmptyBorder(16, 18, 16, 18));
        add(backgroundPanel, BorderLayout.CENTER);

        buildInterface();
        controller.setLobbyPanel(this);
        updateControls();
    }

    private void buildInterface() {
        backgroundPanel.add(buildHeader(), BorderLayout.NORTH);
        backgroundPanel.add(buildMainContent(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 6));
        header.setBackground(new Color(14, 24, 47, 235));
        header.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(12, 15, 12, 15)
        ));

        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("BALAI DESA HOLLOW NIGHT");
        title.setForeground(UiTheme.TEXT);
        title.setFont(new Font("Georgia", Font.BOLD, 21));

        roomCodeLabel.setForeground(UiTheme.GOLD);
        roomCodeLabel.setFont(new Font("Monospaced", Font.BOLD, 13));
        serverAddressLabel.setForeground(UiTheme.MUTED);
        serverAddressLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));

        JPanel roomInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        roomInfo.setOpaque(false);
        roomInfo.add(roomCodeLabel);
        roomInfo.add(copyCodeButton);
        roomInfo.add(playerCountLabel);

        identity.add(title);
        identity.add(Box.createVerticalStrut(6));
        identity.add(roomInfo);
        identity.add(Box.createVerticalStrut(3));
        identity.add(serverAddressLabel);

        roomStatusLabel.setForeground(UiTheme.GREEN);
        roomStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 11));

        UiTheme.styleButton(copyCodeButton, UiTheme.NIGHT_CARD, UiTheme.TEXT);
        UiTheme.styleButton(exitButton, new Color(110, 49, 58), Color.WHITE);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        roomStatusLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        exitButton.setAlignmentX(Component.RIGHT_ALIGNMENT);
        right.add(roomStatusLabel);
        right.add(Box.createVerticalStrut(8));
        right.add(exitButton);

        header.add(identity, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);

        copyCodeButton.addActionListener(e -> copyRoomCode());
        exitButton.addActionListener(e -> leaveRoom());
        playerCountLabel.setForeground(UiTheme.GOLD);
        playerCountLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        return header;
    }

    private JSplitPane buildMainContent() {
        JPanel left = buildPlayerArea();
        JPanel right = buildChatArea();

        JSplitPane split = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            left,
            right
        );
        split.setResizeWeight(0.70);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);
        split.setContinuousLayout(true);
        right.setMinimumSize(new Dimension(260, 300));
        return split;
    }

    private JPanel buildPlayerArea() {
        JPanel panel = new JPanel(new BorderLayout(9, 9));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(2, 0, 2, 8));

        JPanel titleBar = new JPanel(new BorderLayout(8, 5));
        titleBar.setOpaque(false);

        JLabel title = new JLabel("WARGA DI BALAI DESA");
        title.setForeground(UiTheme.TEXT);
        title.setFont(new Font("Georgia", Font.BOLD, 18));

        selectedInfoLabel.setForeground(UiTheme.MUTED);
        selectedInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));

        titleBar.add(title, BorderLayout.WEST);
        titleBar.add(selectedInfoLabel, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titleBar, BorderLayout.CENTER);

        UiTheme.styleButton(viewProfileButton, UiTheme.NIGHT_CARD, UiTheme.TEXT);
        UiTheme.styleButton(kickButton, new Color(126, 48, 58), Color.WHITE);

        playerGrid.setOpaque(false);
        JScrollPane gridScroll = new JScrollPane(playerGrid);
        gridScroll.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(85, 98, 122, 130), 1, true),
            new EmptyBorder(8, 8, 8, 8)
        ));
        gridScroll.setOpaque(false);
        gridScroll.getViewport().setOpaque(false);
        gridScroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setOpaque(true);
        footer.setBackground(new Color(14, 24, 47, 225));
        footer.setBorder(new EmptyBorder(10, 12, 10, 12));

        statusLabel.setForeground(UiTheme.MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        UiTheme.styleButton(startButton, new Color(115, 83, 181), Color.WHITE);
        startButton.setPreferredSize(new Dimension(210, 42));
        startButton.setFont(new Font("SansSerif", Font.BOLD, 12));

        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionButtons.setOpaque(false);
        actionButtons.add(viewProfileButton);
        actionButtons.add(kickButton);

        JPanel bottomControls = new JPanel(new BorderLayout(8, 0));
        bottomControls.setOpaque(false);
        bottomControls.add(actionButtons, BorderLayout.WEST);
        bottomControls.add(startButton, BorderLayout.EAST);

        JPanel footerContent = new JPanel(new BorderLayout(5, 7));
        footerContent.setOpaque(false);
        footerContent.add(statusLabel, BorderLayout.NORTH);
        footerContent.add(bottomControls, BorderLayout.SOUTH);
        footer.add(footerContent, BorderLayout.CENTER);

        panel.add(top, BorderLayout.NORTH);
        panel.add(gridScroll, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);

        viewProfileButton.addActionListener(e -> openSelectedProfile());
        kickButton.addActionListener(e -> kickSelectedPlayers());
        startButton.addActionListener(e -> toggleStartCountdown());

        return panel;
    }

    private JPanel buildChatArea() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(new Color(14, 24, 47, 235));
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(13, 13, 13, 13)
        ));

        JPanel heading = new JPanel(new BorderLayout(5, 3));
        heading.setOpaque(false);

        JLabel title = new JLabel("RUANG OBROLAN");
        title.setForeground(UiTheme.TEXT);
        title.setFont(new Font("Georgia", Font.BOLD, 17));

        JLabel subtitle = new JLabel("Chat Lobby dan catatan sistem");
        subtitle.setForeground(UiTheme.MUTED);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));

        JPanel headingText = new JPanel();
        headingText.setOpaque(false);
        headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS));
        headingText.add(title);
        headingText.add(Box.createVerticalStrut(4));
        headingText.add(subtitle);
        heading.add(headingText, BorderLayout.CENTER);

        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setBackground(UiTheme.NIGHT_CARD);
        chatArea.setForeground(UiTheme.TEXT);
        chatArea.setCaretColor(UiTheme.TEXT);
        chatArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chatArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        chatArea.setText("Selamat datang di Balai Desa.\n\n"
            + "Pesan pemain dan aktivitas room akan muncul di sini.");

        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(null);
        chatScroll.getViewport().setBackground(UiTheme.NIGHT_CARD);
        chatScroll.getVerticalScrollBar().setUnitIncrement(14);

        UiTheme.styleButton(sendChatButton, UiTheme.BLUE, Color.WHITE);
        chatInput.setBackground(UiTheme.NIGHT_CARD);
        chatInput.setForeground(UiTheme.TEXT);
        chatInput.setCaretColor(UiTheme.TEXT);
        chatInput.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chatInput.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(9, 10, 9, 10)
        ));
        chatInput.setToolTipText("Ketik pesan untuk semua pemain di lobby");

        JPanel composer = new JPanel(new BorderLayout(6, 0));
        composer.setOpaque(false);
        composer.add(chatInput, BorderLayout.CENTER);
        composer.add(sendChatButton, BorderLayout.EAST);

        panel.add(heading, BorderLayout.NORTH);
        panel.add(chatScroll, BorderLayout.CENTER);
        panel.add(composer, BorderLayout.SOUTH);

        sendChatButton.addActionListener(e -> sendLobbyChat());
        chatInput.addActionListener(e -> sendLobbyChat());
        return panel;
    }

    // -----------------------------------------------------
    // Data dan update dari ClientController
    // -----------------------------------------------------

    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    public void setLocalPlayerId(int playerId) {
        this.localPlayerId = playerId;
        updateControls();
    }

    public void setServerAddress(String address) {
        serverAddress = address == null ? "" : address;
        serverAddressLabel.setText(
            serverAddress.isEmpty() ? "Server belum terhubung" : "Alamat Host: " + serverAddress
        );
    }

    public void setRoomInfo(String code, String status, int playerCount, int maxPlayers) {
        roomCode = code == null ? "" : code;
        roomStatus = status == null ? "CLOSED" : status;
        serverPlayerCount = Math.max(0, playerCount);
        this.maxPlayers = maxPlayers < 1 ? 12 : Math.min(12, maxPlayers);

        roomCodeLabel.setText("KODE ROOM: " + (roomCode.isEmpty() ? "-" : roomCode));
        playerCountLabel.setText(getDisplayedPlayerCount() + " / " + this.maxPlayers + " PEMAIN");
        roomStatusLabel.setText(displayRoomStatus(roomStatus));
        updateControls();
    }

    public void beginPlayerSnapshot() {
        players.clear();
        selectedPlayerIds.clear();
        renderPlayerGrid();
        updateControls();
    }

    public void refreshPlayers(ArrayList<PlayerViewData> latestPlayers) {
        if (latestPlayers == null) {
            return;
        }

        players.clear();
        for (PlayerViewData player : latestPlayers) {
            if (player != null && players.size() < 12) {
                players.put(player.getId(), player);
            }
        }
        selectedPlayerIds.retainAll(players.keySet());
        serverPlayerCount = players.size();
        playerCountLabel.setText(getDisplayedPlayerCount() + " / " + maxPlayers + " PEMAIN");

        renderPlayerGrid();
        updateControls();
    }

    public void appendLobbyChat(String sender, String content, boolean systemMessage) {
        if (sender == null || sender.trim().isEmpty()) {
            sender = systemMessage ? "SISTEM" : "Pemain";
        }
        appendChatLine(sender, content, systemMessage);
    }

    public void appendSystemLog(String message) {
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        appendChatLine("SISTEM", message, true);
    }

    public void showStatus(String message) {
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        statusLabel.setText(message);
    }

    public void clearRoom() {
        cancelStartCountdown(null);
        roomCode = "";
        roomStatus = "CLOSED";
        serverPlayerCount = 0;
        selectedPlayerIds.clear();
        players.clear();
        roomCodeLabel.setText("KODE ROOM: -");
        playerCountLabel.setText("0 / 12 PEMAIN");
        roomStatusLabel.setText("BELUM MEMILIKI ROOM");
        chatArea.setText("Anda telah keluar dari room.\n\nBuat room atau gabung melalui menu utama.");
        statusLabel.setText("Buat room atau gabung menggunakan kode dari Host.");
        renderPlayerGrid();
        updateControls();
    }

    // -----------------------------------------------------
    // Kartu pemain: grid 3 kolom x maksimal 4 baris.
    // Baris berisi 1 atau 2 pemain ditampilkan simetris di tengah.
    // -----------------------------------------------------

    private void renderPlayerGrid() {
        playerGrid.removeAll();

        ArrayList<PlayerViewData> list = new ArrayList<>(players.values());
        int row = 0;

        for (int start = 0; start < list.size(); start += 3) {
            int count = Math.min(3, list.size() - start);
            int[] columns;
            if (count == 1) {
                columns = new int[]{1};
            } else if (count == 2) {
                columns = new int[]{0, 2};
            } else {
                columns = new int[]{0, 1, 2};
            }

            for (int column = 0; column < 3; column++) {
                PlayerViewData playerAtColumn = null;
                for (int i = 0; i < count; i++) {
                    if (columns[i] == column) {
                        playerAtColumn = list.get(start + i);
                        break;
                    }
                }

                Component cell;
                if (playerAtColumn == null) {
                    JPanel emptyCell = new JPanel();
                    emptyCell.setOpaque(false);
                    emptyCell.setPreferredSize(new Dimension(190, 104));
                    cell = emptyCell;
                } else {
                    cell = createPlayerCard(playerAtColumn);
                }

                GridBagConstraints constraints = new GridBagConstraints();
                constraints.gridx = column;
                constraints.gridy = row;
                constraints.weightx = 1;
                constraints.weighty = 0;
                constraints.fill = GridBagConstraints.HORIZONTAL;
                constraints.insets = new Insets(7, 7, 7, 7);
                playerGrid.add(cell, constraints);
            }
            row++;
        }

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = Math.max(0, row);
        filler.gridwidth = 3;
        filler.weightx = 1;
        filler.weighty = 1;
        filler.fill = GridBagConstraints.BOTH;
        JPanel fillerPanel = new JPanel();
        fillerPanel.setOpaque(false);
        playerGrid.add(fillerPanel, filler);

        playerGrid.revalidate();
        playerGrid.repaint();
        selectedInfoLabel.setText(selectedPlayerIds.size() + " pemain dipilih");
    }

    private JToggleButton createPlayerCard(PlayerViewData player) {
        JToggleButton card = new JToggleButton();
        card.setHorizontalAlignment(SwingConstants.LEFT);
        card.setHorizontalTextPosition(SwingConstants.RIGHT);
        card.setVerticalTextPosition(SwingConstants.CENTER);
        card.setIconTextGap(12);
        card.setIcon(UiTheme.loadVillagerAvatarByIndex(player.getAvatarIndex(), 60));
        card.setText(buildPlayerCardText(player));
        card.setToolTipText("Klik untuk memilih. Klik dua kali atau pilih Lihat Profil untuk membuka profil.");
        card.setPreferredSize(new Dimension(210, 104));
        card.setMinimumSize(new Dimension(175, 92));
        card.setFocusPainted(false);
        card.setOpaque(true);
        card.setSelected(selectedPlayerIds.contains(player.getId()));
        applyPlayerCardStyle(card, selectedPlayerIds.contains(player.getId()));

        card.addActionListener(e -> {
            if (card.isSelected()) {
                selectedPlayerIds.add(player.getId());
            } else {
                selectedPlayerIds.remove(player.getId());
            }
            applyPlayerCardStyle(card, card.isSelected());
            selectedInfoLabel.setText(selectedPlayerIds.size() + " pemain dipilih");
            updateControls();
        });

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() >= 2) {
                    openPlayerProfile(player.getId());
                }
            }
        });

        return card;
    }

    private String buildPlayerCardText(PlayerViewData player) {
        String displayName = UiTheme.escapeHtml(player.getName());
        String username = UiTheme.escapeHtml(player.getUsername());
        String hostLabel = player.isHost() ? "  <font color='#E6B153'>♛ HOST</font>" : "";
        String connectionLabel = player.isConnected()
            ? "<font color='#54BE89'>● Terhubung</font>"
            : "<font color='#D25B63'>● Terputus</font>";

        return "<html><div style='width:125px'>"
            + "<b>" + displayName + "</b>" + hostLabel + "<br>"
            + "<font color='#ADBCD3'>@" + username + "</font><br>"
            + connectionLabel
            + "</div></html>";
    }

    private void applyPlayerCardStyle(JToggleButton card, boolean selected) {
        card.setBackground(selected ? new Color(65, 82, 122) : UiTheme.NIGHT_CARD);
        card.setForeground(UiTheme.TEXT);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(selected ? UiTheme.GOLD : UiTheme.BORDER, selected ? 2 : 1, true),
            new EmptyBorder(9, 10, 9, 10)
        ));
        card.setFont(new Font("SansSerif", Font.PLAIN, 12));
    }

    // -----------------------------------------------------
    // Profil, kick, countdown, chat, dan tombol keluar.
    // -----------------------------------------------------

    private void openSelectedProfile() {
        if (selectedPlayerIds.size() != 1) {
            showStatus("Pilih tepat satu pemain untuk melihat profil.");
            return;
        }
        int targetId = selectedPlayerIds.iterator().next();
        openPlayerProfile(targetId);
    }

    private void openPlayerProfile(int targetPlayerId) {
        if (!players.containsKey(targetPlayerId)) {
            showStatus("Pemain tidak lagi berada dalam room.");
            return;
        }
        boolean ownProfile = targetPlayerId == localPlayerId;
        PlayerProfileDialog dialog = new PlayerProfileDialog(
            SwingUtilities.getWindowAncestor(this),
            controller,
            ownProfile ? 0 : targetPlayerId,
            ownProfile,
            null
        );
        dialog.setVisible(true);
    }

    private void kickSelectedPlayers() {
        if (!controller.isLocalHost()) {
            showStatus("Hanya Host yang dapat mengeluarkan pemain.");
            return;
        }

        ArrayList<Integer> targets = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        for (Integer playerId : selectedPlayerIds) {
            if (playerId == null || playerId == localPlayerId) {
                continue;
            }
            PlayerViewData player = players.get(playerId);
            if (player != null && !player.isHost()) {
                targets.add(playerId);
                names.add(player.getName());
            }
        }

        if (targets.isEmpty()) {
            showStatus("Pilih satu atau beberapa pemain selain Host.");
            return;
        }

        String description;
        if (names.size() == 1) {
            description = "Keluarkan " + names.get(0) + " dari room?";
        } else {
            description = "Keluarkan " + names.size() + " pemain terpilih dari room?";
        }

        if (ConfirmActionDialog.show(this, "Keluarkan Pemain", description)) {
            controller.removePlayers(targets);
            selectedPlayerIds.clear();
            renderPlayerGrid();
            updateControls();
            showStatus("Permintaan mengeluarkan pemain dikirim ke server.");
        }
    }

    private void toggleStartCountdown() {
        if (!controller.isLocalHost()) {
            showStatus("Hanya Host yang dapat memulai pertandingan.");
            return;
        }

        if (startCountdownActive) {
            cancelStartCountdown("Hitung mundur dibatalkan oleh Host.");
            return;
        }

        if (!controller.canStartMatch()) {
            showStatus("Minimal 6 pemain harus terhubung dan aktif untuk memulai.");
            return;
        }

        startCountdownActive = true;
        countdownRemaining = COUNTDOWN_SECONDS;
        startButton.setText("Batalkan (" + countdownRemaining + ")");
        statusLabel.setText("Pertandingan dimulai dalam " + countdownRemaining
            + " detik. Klik Batalkan untuk membatalkan.");
        updateControls();

        countdownTimer = new Timer(1000, e -> {
            if (!controller.canStartMatch()) {
                cancelStartCountdown("Hitung mundur dibatalkan: pemain tidak lagi memenuhi syarat.");
                return;
            }

            countdownRemaining--;
            if (countdownRemaining <= 0) {
                stopCountdownTimer();
                startCountdownActive = false;
                startButton.setText("Memulai...");
                startButton.setEnabled(false);
                statusLabel.setText("Host memulai pertandingan...");
                controller.startMatch();
                return;
            }

            startButton.setText("Batalkan (" + countdownRemaining + ")");
            statusLabel.setText("Pertandingan dimulai dalam " + countdownRemaining
                + " detik. Klik Batalkan untuk membatalkan.");
        });
        countdownTimer.start();
    }

    private void cancelStartCountdown(String message) {
        stopCountdownTimer();
        boolean wasActive = startCountdownActive;
        startCountdownActive = false;
        countdownRemaining = 0;
        startButton.setText("Mulai Pertandingan");
        if (message != null && wasActive) {
            statusLabel.setText(message);
        }
        updateControls();
    }

    private void stopCountdownTimer() {
        if (countdownTimer != null) {
            countdownTimer.stop();
            countdownTimer = null;
        }
    }

    private void sendLobbyChat() {
        String content = chatInput.getText().trim();
        if (content.isEmpty()) {
            return;
        }
        if (roomCode.isEmpty() || !"WAITING".equals(roomStatus)) {
            showStatus("Chat lobby hanya tersedia ketika room menunggu pemain.");
            return;
        }
        if (content.length() > 500) {
            showStatus("Pesan maksimal 500 karakter.");
            return;
        }
        controller.sendLobbyChat(content);
        chatInput.setText("");
    }

    private void copyRoomCode() {
        if (roomCode == null || roomCode.isEmpty()) {
            showStatus("Kode room belum tersedia.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
            new StringSelection(roomCode), null
        );
        showStatus("Kode room " + roomCode + " berhasil disalin.");
    }

    private void leaveRoom() {
        if (roomCode.isEmpty()) {
            if (onLogout != null) {
                onLogout.run();
            }
            return;
        }
        if (ConfirmActionDialog.show(
                this,
                "Keluar Room",
                controller.isLocalHost()
                    ? "Keluar sebagai Host akan menutup room untuk semua pemain. Lanjutkan?"
                    : "Kamu akan meninggalkan room. Lanjutkan?")) {
            cancelStartCountdown(null);
            if (onLogout != null) {
                onLogout.run();
            }
        }
    }

    private void appendChatLine(String sender, String content, boolean systemMessage) {
        if (content == null || content.trim().isEmpty()) {
            return;
        }
        String time = LocalTime.now().withNano(0).toString();
        String prefix = systemMessage ? "[KRONIK] " : "[LOBBY] ";
        chatArea.append("[" + time + "] " + prefix + sender + ": " + content.trim() + "\n\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void updateControls() {
        boolean inRoom = roomCode != null && !roomCode.isEmpty();
        boolean host = controller.isLocalHost() && "WAITING".equals(roomStatus) && inRoom;
        boolean exactlyOneSelected = selectedPlayerIds.size() == 1;

        copyCodeButton.setEnabled(inRoom);
        viewProfileButton.setVisible(exactlyOneSelected);
        viewProfileButton.setEnabled(exactlyOneSelected);

        kickButton.setVisible(host);
        kickButton.setEnabled(host && hasKickableSelection());
        kickButton.setText("Keluarkan Pemain (" + countKickableSelection() + ")");

        startButton.setVisible(host);
        startButton.setEnabled(host && (startCountdownActive || controller.canStartMatch()));

        chatInput.setEnabled(inRoom && "WAITING".equals(roomStatus));
        sendChatButton.setEnabled(inRoom && "WAITING".equals(roomStatus));
        exitButton.setEnabled(true);

        if (!host && startCountdownActive) {
            cancelStartCountdown("Hitung mundur dibatalkan.");
        }
    }

    private boolean hasKickableSelection() {
        return countKickableSelection() > 0;
    }

    private int countKickableSelection() {
        int count = 0;
        for (Integer id : selectedPlayerIds) {
            PlayerViewData player = players.get(id);
            if (id != null && id != localPlayerId && player != null && !player.isHost()) {
                count++;
            }
        }
        return count;
    }

    private int getDisplayedPlayerCount() {
        return players.isEmpty() ? serverPlayerCount : players.size();
    }

    private String displayRoomStatus(String status) {
        if ("WAITING".equals(status)) {
            return "MENUNGGU PEMAIN";
        }
        if ("PLAYING".equals(status)) {
            return "PERTANDINGAN BERLANGSUNG";
        }
        if ("CLOSED".equals(status)) {
            return "ROOM DITUTUP";
        }
        return status;
    }

    private static class LobbyBackgroundPanel extends JPanel {
        private final Image backgroundImage;

        private LobbyBackgroundPanel() {
            ImageIcon icon = UiTheme.loadProjectImageIcon("backgrounds/01-lobby-hall-background.png");
            backgroundImage = icon == null ? null : icon.getImage();
            setOpaque(true);
            setBackground(UiTheme.NIGHT_BG);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (backgroundImage != null && backgroundImage.getWidth(this) > 0) {
                double scale = Math.max(
                    (double) getWidth() / backgroundImage.getWidth(this),
                    (double) getHeight() / backgroundImage.getHeight(this)
                );
                int width = (int) Math.ceil(backgroundImage.getWidth(this) * scale);
                int height = (int) Math.ceil(backgroundImage.getHeight(this) * scale);
                int x = (getWidth() - width) / 2;
                int y = (getHeight() - height) / 2;
                g.drawImage(backgroundImage, x, y, width, height, this);
            }
            g.setComposite(AlphaComposite.SrcOver.derive(0.68f));
            g.setColor(new Color(8, 16, 34));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }
}
