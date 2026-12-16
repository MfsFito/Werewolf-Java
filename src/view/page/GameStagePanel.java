// TIO

package view.page;

import controller.ClientController;
import view.PlayerViewData;
import view.UiTheme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import model.enums.ActionType;
import model.enums.GamePhase;
import view.dialog.ConfirmActionDialog;

/**
 * Panel stage tengah GamePanel untuk fase, target aksi, voting, dan notifikasi.
 */
class GameStagePanel extends JPanel {

    private final ClientController controller;
    private final Runnable onOpenFullLog;

    private final CardLayout stageLayout = new CardLayout();
    private final JPanel stageCards = new JPanel(stageLayout);
    private final JPanel stageWrapper;
    private final JPanel stageHeader;

    private JLabel phaseTitleLabel;
    private JLabel roundTitleLabel;
    private JLabel timerLabel;
    private JLabel roleBadgeLabel;
    private JLabel roleLabel;
    private JLabel instructionLabel;
    private JLabel toastLabel;
    private JPanel nightTargetGrid;
    private JPanel votingTargetGrid;
    private JButton nightActionButton;
    private Timer toastTimer;

    private int selectedTargetId = -1;

    GameStagePanel(ClientController controller, Runnable onOpenFullLog) {
        this.controller = controller;
        this.onOpenFullLog = onOpenFullLog;

        setLayout(new BorderLayout(8, 8));
        setOpaque(false);

        stageWrapper = UiTheme.cardPanel(UiTheme.NIGHT_BG);
        stageWrapper.setLayout(new BorderLayout(10, 10));
        stageWrapper.setBorder(new EmptyBorder(12, 12, 12, 12));

        stageHeader = buildStageHeader();
        stageWrapper.add(stageHeader, BorderLayout.NORTH);

        stageCards.setOpaque(false);
        stageCards.add(buildWaitingCard(), "WAITING");
        stageCards.add(buildNightIdleCard(), "NIGHT_IDLE");
        stageCards.add(buildNightActionCard(), "NIGHT_ACTION");
        stageCards.add(buildDawnCard(), "DAWN");
        stageCards.add(buildDiscussionCard(), "DAY_DISCUSSION");
        stageCards.add(buildVotingCard(), "DAY_VOTING");
        stageCards.add(buildFinishedCard(), "FINISHED");

        stageWrapper.add(stageCards, BorderLayout.CENTER);

        toastLabel = UiTheme.bodyLabel(" ", UiTheme.TEXT);
        toastLabel.setOpaque(true);
        toastLabel.setBackground(new Color(45, 65, 102));
        toastLabel.setBorder(new EmptyBorder(8, 10, 8, 10));

        add(stageWrapper, BorderLayout.CENTER);
        add(toastLabel, BorderLayout.SOUTH);
    }

    private JPanel buildStageHeader() {
        JPanel header = UiTheme.cardPanel(UiTheme.NIGHT_CARD);
        header.setLayout(new BorderLayout(10, 5));
        header.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));

        phaseTitleLabel = UiTheme.heading("Menunggu Pertandingan");
        phaseTitleLabel.setFont(new Font("Georgia", Font.BOLD, 21));
        roleBadgeLabel = UiTheme.bodyLabel("Role: Menunggu pembagian", UiTheme.MUTED);
        titlePanel.add(phaseTitleLabel);
        titlePanel.add(Box.createVerticalStrut(3));
        titlePanel.add(roleBadgeLabel);

        JPanel status = new JPanel();
        status.setOpaque(false);
        status.setLayout(new BoxLayout(status, BoxLayout.Y_AXIS));
        roundTitleLabel = UiTheme.bodyLabel("Ronde 0", UiTheme.MUTED);
        timerLabel = UiTheme.heading("--:--");
        timerLabel.setForeground(UiTheme.GOLD);
        timerLabel.setFont(new Font("Monospaced", Font.BOLD, 22));
        status.add(roundTitleLabel);
        status.add(timerLabel);

        header.add(titlePanel, BorderLayout.CENTER);
        header.add(status, BorderLayout.EAST);
        return header;
    }

    private JPanel buildWaitingCard() {
        JPanel panel = UiTheme.cardPanel(UiTheme.NIGHT_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.heading("Menunggu Para Pemain");
        JLabel text = UiTheme.bodyLabel("Host akan memulai pertandingan setelah pemain siap.", UiTheme.MUTED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(12));
        content.add(text);
        panel.add(content);
        return panel;
    }

    private JPanel buildNightIdleCard() {
        JPanel panel = UiTheme.cardPanel(UiTheme.NIGHT_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.heading("Malam Menyelimuti Desa");
        JLabel text = UiTheme.bodyLabel("Tidak ada aksi malam yang aktif untukmu. Tunggu hingga fajar.", UiTheme.MUTED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(text);
        panel.add(content);
        return panel;
    }

    private JPanel buildNightActionCard() {
        JPanel panel = UiTheme.cardPanel(UiTheme.NIGHT_BG);
        panel.setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        roleLabel = UiTheme.heading("Role: -");
        roleLabel.setForeground(UiTheme.GOLD);
        instructionLabel = UiTheme.bodyLabel("Pilih target untuk aksi malam.", UiTheme.MUTED);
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
        UiTheme.styleButton(nightActionButton, UiTheme.GOLD, Color.BLACK);
        nightActionButton.setEnabled(false);
        nightActionButton.addActionListener(e -> submitNightAction());

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.setOpaque(false);
        bottom.add(UiTheme.bodyLabel("Aksi akan diperiksa oleh Host.", UiTheme.MUTED), BorderLayout.NORTH);
        bottom.add(nightActionButton, BorderLayout.SOUTH);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildDawnCard() {
        JPanel panel = UiTheme.cardPanel(UiTheme.DAY_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.heading("Fajar Menyingsing");
        title.setForeground(UiTheme.GOLD);
        JLabel text = UiTheme.bodyLabel("Host sedang menyelesaikan aksi malam dan efek eliminasi.", UiTheme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(text);
        panel.add(content);
        return panel;
    }

    private JPanel buildDiscussionCard() {
        JPanel panel = UiTheme.cardPanel(UiTheme.DAY_BG);
        panel.setLayout(new BorderLayout(10, 10));

        JLabel title = UiTheme.heading("Sidang Desa");
        title.setForeground(UiTheme.GOLD);
        title.setFont(new Font("Georgia", Font.BOLD, 28));

        JLabel text = UiTheme.bodyLabel("Diskusikan kejadian malam. Cari tahu siapa yang mencurigakan.", UiTheme.TEXT);
        JLabel note = UiTheme.bodyLabel("Public Chat aktif untuk pemain hidup. Pemain gugur hanya dapat membaca.", UiTheme.MUTED);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        note.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(title);
        center.add(Box.createVerticalStrut(12));
        center.add(text);
        center.add(Box.createVerticalStrut(20));
        center.add(note);

        JButton openLogButton = new JButton("Buka Kronik Desa");
        UiTheme.styleButton(openLogButton, UiTheme.GOLD, Color.BLACK);
        openLogButton.addActionListener(e -> {
            if (onOpenFullLog != null) {
                onOpenFullLog.run();
            }
        });

        panel.add(center, BorderLayout.CENTER);
        panel.add(openLogButton, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildVotingCard() {
        JPanel panel = UiTheme.cardPanel(UiTheme.DAY_BG);
        panel.setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.heading("Voting Siang");
        title.setForeground(UiTheme.GOLD);
        JLabel hint = UiTheme.bodyLabel("Klik pertama memilih. Klik kedua mengunci atau mengganti lalu mengunci suara.", UiTheme.TEXT);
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
        JPanel panel = UiTheme.cardPanel(UiTheme.NIGHT_BG);
        panel.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel title = UiTheme.heading("Pertandingan Selesai");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton backButton = new JButton("Kembali ke Lobby");
        UiTheme.styleButton(backButton, UiTheme.GOLD, Color.BLACK);
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.addActionListener(e -> controller.returnToLobby());

        content.add(title);
        content.add(Box.createVerticalStrut(16));
        content.add(backButton);
        panel.add(content);
        return panel;
    }

    void updateHeader(GamePhase phase, int round) {
        phaseTitleLabel.setText(controller.displayPhaseName(phase));
        roundTitleLabel.setText("Ronde " + round);
        applyTheme(phase);
    }

    void updateTimerText(int remainingSeconds) {
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        timerLabel.setText(String.format("%02d:%02d", minutes, seconds));
    }

    void updateRoleDisplay() {
        String role = controller.getLocalRole();
        String faction = controller.getLocalFaction();
        if (role == null || role.isEmpty()) {
            roleBadgeLabel.setText("Role: Menunggu pembagian");
            roleLabel.setText("Role: -");
        } else {
            String summary = "Role: " + controller.displayRoleName(role) + " | Faksi: " + faction;
            roleBadgeLabel.setText(summary);
            roleLabel.setText(summary);
        }
        instructionLabel.setText(controller.getRoleInstruction());
    }

    void showStageForPhase(GamePhase phase) {
        if (phase == GamePhase.NIGHT) {
            boolean canAct = controller.isLocalAlive() && controller.getLocalNightActionType() != ActionType.NONE;
            showStage(canAct ? "NIGHT_ACTION" : "NIGHT_IDLE");
        } else if (phase == GamePhase.DAWN) {
            showStage("DAWN");
        } else if (phase == GamePhase.DAY_DISCUSSION) {
            showStage("DAY_DISCUSSION");
        } else if (phase == GamePhase.DAY_VOTING) {
            showStage("DAY_VOTING");
        } else if (phase == GamePhase.FINISHED) {
            showStage("FINISHED");
        } else {
            showStage("WAITING");
        }
    }

    void clearSelectedTarget() {
        selectedTargetId = -1;
    }

    void refreshTargetCards(ArrayList<PlayerViewData> players) {
        if (selectedTargetId >= 0) {
            PlayerViewData selected = controller.findPlayerById(selectedTargetId);
            if (selected == null || !selected.isAlive()) {
                selectedTargetId = -1;
            }
        }

        nightTargetGrid.removeAll();
        for (PlayerViewData player : players) {
            if (!controller.canTargetAtNight(player)) {
                continue;
            }
            nightTargetGrid.add(createTargetButton(player, false));
        }
        nightTargetGrid.revalidate();
        nightTargetGrid.repaint();

        votingTargetGrid.removeAll();
        for (PlayerViewData player : players) {
            if (!player.isAlive() || player.getId() == controller.getPlayerId()) {
                continue;
            }
            votingTargetGrid.add(createTargetButton(player, true));
        }
        votingTargetGrid.revalidate();
        votingTargetGrid.repaint();

        nightActionButton.setEnabled(selectedTargetId >= 0 && controller.canSubmitNightActionNow());
    }

    private JButton createTargetButton(PlayerViewData player, boolean voting) {
        boolean isSelected = player.getId() == selectedTargetId;
        String stateText = isSelected
            ? "TARGET DIPILIH"
            : (player.getId() == controller.getPlayerId() ? "KAMU" : "Pilih pemain");

        JButton button = new JButton(
            "<html><center><b>#" + String.format("%02d", player.getId())
            + "</b><br>" + UiTheme.escapeHtml(player.getName())
            + "<br><font size='2'>" + stateText + "</font></center></html>"
        );
        button.setBackground(isSelected ? new Color(100, 73, 37) : UiTheme.NIGHT_CARD);
        button.setForeground(UiTheme.TEXT);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(new LineBorder(
            isSelected ? UiTheme.GOLD : new Color(70, 88, 119),
            isSelected ? 2 : 1,
            true
        ));
        button.setPreferredSize(new Dimension(112, 78));

        boolean enabled = voting
            ? controller.canSubmitDayVoteNow()
            : controller.canSubmitNightActionNow();
        button.setEnabled(enabled);

        button.addActionListener(e -> {
            if (voting) {
                selectDayVoteTarget(player.getId());
            } else {
                selectedTargetId = player.getId();
                refreshTargetCards(controller.getPlayers());
                showToast("Target dipilih: " + player.getName());
            }
        });
        return button;
    }

    private void submitNightAction() {
        if (selectedTargetId < 0 || !controller.canSubmitNightActionNow()) {
            return;
        }
        if (controller.needsNightActionConfirmation()) {
            boolean ok = ConfirmActionDialog.show(
                this,
                "Segel Perlindungan",
                "Pilihan Guardian langsung terkunci dan tidak dapat diubah malam ini. Lanjutkan?"
            );
            if (!ok) {
                return;
            }
        }

        if (controller.submitNightAction(selectedTargetId)) {
            refreshTargetCards(controller.getPlayers());
            showToast("Aksi dikirim ke Host. Menunggu validasi...");
        }
    }

    private void selectDayVoteTarget(int targetId) {
        if (!controller.canSubmitDayVoteNow()) {
            return;
        }
        selectedTargetId = targetId;
        if (controller.submitDayVote(targetId)) {
            refreshTargetCards(controller.getPlayers());
            showToast("Mengirim suara ke Host...");
        }
    }

    void showToast(String message) {
        String text = (message == null || message.trim().isEmpty()) ? " " : message;
        toastLabel.setText(text);

        if (toastTimer != null) {
            toastTimer.stop();
        }
        toastTimer = new Timer(3000, e -> {
            toastLabel.setText(" ");
            toastTimer.stop();
        });
        toastTimer.setRepeats(false);
        toastTimer.start();
    }

    void stopToastTimer() {
        if (toastTimer != null) {
            toastTimer.stop();
        }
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

        stageWrapper.setBackground(day ? UiTheme.DAY_BG : UiTheme.NIGHT_BG);
        stageHeader.setBackground(day ? UiTheme.DAY_CARD : UiTheme.NIGHT_CARD);
        repaint();
    }
}
