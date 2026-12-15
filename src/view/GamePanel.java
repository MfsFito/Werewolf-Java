// TIO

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