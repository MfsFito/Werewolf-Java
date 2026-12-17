package view.page;

import controller.ClientController;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import util.MusicPlayer;
import view.PlayerViewData;
import view.RoundedButton;
import view.RoundedPanel;
import view.UiTheme;
import view.dialog.ConfirmActionDialog;
import view.dialog.DawnResolutionDialog;
import view.dialog.RoleRevealResultDialog;
import view.dialog.SeerInspectionDialog;

/**
 * Panel utama setelah Host memulai pertandingan.
 * Mengelola transisi dari layar Match (Role Reveal) menuju layar In-Game,
 * beserta tema visual per fase, timer, dan pemutaran musik latar.
 */
public class GamePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final String CARD_REVEAL = "REVEAL";
    private static final String CARD_INGAME = "INGAME";
    private static final int REVEAL_SECONDS = 8;

    private final ClientController controller;
    private final MusicPlayer musicPlayer;
    private final CardLayout rootLayout = new CardLayout();

    private final MatchRevealPanel matchRevealPanel;
    private final GameBackdropPanel inGameBackdrop;
    private final GameStagePanel stagePanel;
    private final GameChatPanel chatPanel;

    private final JLabel phaseBannerLabel;
    private final RoundedPanel phaseBannerPill;
    private final JLabel aliveCounterLabel;
    private final RoundedPanel aliveCounterPill;
    private final RoundedButton audioToggleButton;
    private final RoundedButton exitButton;

    private final ArrayList<String> dawnEvents = new ArrayList<>();
    private final ArrayList<String> finalRoles = new ArrayList<>();
    private String pendingSeerTarget;
    private String pendingSeerRole;
    private SeerInspectionDialog activeSeerDialog;

    private Timer displayTimer;
    private Timer revealTimer;
    private int remainingSeconds;
    private int revealRemaining;
    private boolean pendingReveal;
    private Runnable onLeaveMatch;

    private Color headerSurface = UiTheme.GAME_SURFACE_NIGHT;
    private Color headerBorder = UiTheme.GAME_BORDER_ASH;
    private Color headerAccent = UiTheme.GAME_CRIMSON_BRIGHT;

    public GamePanel(ClientController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("ClientController tidak boleh null.");
        }
        this.controller = controller;
        this.musicPlayer = MusicPlayer.getInstance();

        this.matchRevealPanel = new MatchRevealPanel(controller);
        this.stagePanel = new GameStagePanel(controller);
        this.chatPanel = new GameChatPanel(controller);
        this.inGameBackdrop = new GameBackdropPanel();

        // Top bar components
        phaseBannerLabel = new JLabel("MENUNGGU PERTANDINGAN", SwingConstants.CENTER);
        phaseBannerLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        phaseBannerLabel.setFont(UiTheme.displayFont(Font.BOLD, 16));
        phaseBannerLabel.setIcon(UiTheme.loadIcon("phase_night.png", 20));
        phaseBannerLabel.setIconTextGap(10);

        phaseBannerPill = new RoundedPanel(new BorderLayout(), headerSurface, UiTheme.withAlpha(headerAccent, 160), 12, 1.4f);
        phaseBannerPill.setBorder(new EmptyBorder(8, 28, 8, 28));
        phaseBannerPill.setPreferredSize(new Dimension(340, 42));
        phaseBannerPill.add(phaseBannerLabel, BorderLayout.CENTER);

        audioToggleButton = new RoundedButton("");
        audioToggleButton.setRadius(12);
        audioToggleButton.setBorder(new EmptyBorder(0, 0, 0, 0));
        audioToggleButton.setPreferredSize(new Dimension(42, 42));
        audioToggleButton.setColors(headerSurface, new Color(54, 46, 54, 232), UiTheme.GAME_INPUT_BG, headerBorder, headerAccent);
        audioToggleButton.addActionListener(e -> {
            musicPlayer.toggleMute();
            syncAudioButton();
        });

        aliveCounterLabel = new JLabel("0/12", SwingConstants.CENTER);
        aliveCounterLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        aliveCounterLabel.setFont(UiTheme.uiFont(Font.BOLD, 14));
        aliveCounterLabel.setIcon(UiTheme.loadIcon("players.png", 20));
        aliveCounterLabel.setIconTextGap(8);

        aliveCounterPill = new RoundedPanel(new BorderLayout(), headerSurface, headerBorder, 12, 1.1f);
        aliveCounterPill.setBorder(new EmptyBorder(6, 14, 6, 14));
        aliveCounterPill.setPreferredSize(new Dimension(106, 42));
        aliveCounterPill.setToolTipText("Jumlah pemain yang masih hidup");
        aliveCounterPill.add(aliveCounterLabel, BorderLayout.CENTER);

        exitButton = new RoundedButton("KELUAR", UiTheme.loadIcon("exit_door.png", 18));
        exitButton.setRadius(12);
        exitButton.setFont(UiTheme.uiFont(Font.BOLD, 12));
        exitButton.setIconTextGap(7);
        exitButton.setPreferredSize(new Dimension(118, 42));
        exitButton.setColors(
            new Color(78, 26, 29, 235),
            new Color(132, 36, 38),
            new Color(82, 24, 26),
            new Color(142, 56, 58),
            UiTheme.GAME_CRIMSON_BRIGHT
        );
        exitButton.addActionListener(e -> handleExitClicked());

        buildUI();
        syncAudioButton();
        controller.setGamePanel(this);
        refreshControls();
    }

    private void buildUI() {
        setLayout(rootLayout);
        setBackground(UiTheme.GAME_BG_OBSIDIAN);

        inGameBackdrop.setLayout(new BorderLayout(0, 10));
        inGameBackdrop.setBorder(new EmptyBorder(12, 16, 12, 16));

        // Top header bar aligned with the 2-column wireframe proportions
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setOpaque(false);

        JPanel phaseCenterHolder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        phaseCenterHolder.setOpaque(false);
        phaseCenterHolder.add(phaseBannerPill);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);
        rightControls.setPreferredSize(new Dimension(346, 42));
        rightControls.add(audioToggleButton);
        rightControls.add(aliveCounterPill);
        rightControls.add(exitButton);

        topBar.add(phaseCenterHolder, BorderLayout.CENTER);
        topBar.add(rightControls, BorderLayout.EAST);

        // Main body: Stage (left) + Room Chat (right)
        chatPanel.setPreferredSize(new Dimension(346, 0));
        chatPanel.setMinimumSize(new Dimension(300, 0));

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(stagePanel, BorderLayout.CENTER);
        body.add(chatPanel, BorderLayout.EAST);

        inGameBackdrop.add(topBar, BorderLayout.NORTH);
        inGameBackdrop.add(body, BorderLayout.CENTER);

        add(matchRevealPanel, CARD_REVEAL);
        add(inGameBackdrop, CARD_INGAME);
        rootLayout.show(this, CARD_INGAME);
    }

    private void syncAudioButton() {
        boolean muted = musicPlayer.isMuted();
        ImageIcon icon = UiTheme.loadIcon(muted ? "sound_off.png" : "sound_on.png", 22);
        audioToggleButton.setIcon(icon);
        audioToggleButton.setText(icon == null ? (muted ? "OFF" : "ON") : "");
        audioToggleButton.setForeground(UiTheme.GAME_TEXT_BONE);
        audioToggleButton.setToolTipText(muted ? "Nyalakan musik latar" : "Bisukan musik latar");
        audioToggleButton.repaint();
    }

    private void handleExitClicked() {
        GamePhase phase = controller.getCurrentPhase();
        if (phase == GamePhase.FINISHED || phase == GamePhase.LOBBY) {
            stopTimers();
            musicPlayer.stop();
            controller.returnToLobby();
            return;
        }
        String message = controller.isLocalHost()
            ? "Keluar saat pertandingan berlangsung akan menutup room untuk semua pemain dan memutus koneksimu. Lanjutkan?"
            : "Keluar saat pertandingan berlangsung akan memutus koneksimu dan menganggapmu gugur. Lanjutkan?";
        if (ConfirmActionDialog.show(this, "Keluar Pertandingan", message)) {
            stopTimers();
            musicPlayer.stop();
            if (onLeaveMatch != null) {
                onLeaveMatch.run();
            } else {
                controller.disconnect();
            }
        }
    }

    // -----------------------------------------------------
    // Public API (dipanggil oleh ClientController & Main)
    // -----------------------------------------------------

    public void setOnLeaveMatch(Runnable onLeaveMatch) {
        this.onLeaveMatch = onLeaveMatch;
    }

    public void updateDayVotes(Map<Integer, Integer> voterToTarget, Set<Integer> lockedVoters) {
        stagePanel.updateDayVotes(voterToTarget, lockedVoters);
    }

    public void resetForNewMatch() {
        stopTimers();
        dawnEvents.clear();
        finalRoles.clear();
        pendingSeerTarget = null;
        pendingSeerRole = null;
        closeActiveSeerDialog();
        chatPanel.clearAll();
        stagePanel.resetForNewMatch();
        matchRevealPanel.refreshRole();
        pendingReveal = true;
        updateAliveCounter(controller.getPlayers());
        syncAudioButton();
    }

    public void setLocalPlayerId(int playerId) {
        refreshControls();
    }

    public void beginPlayerSnapshot() {
        ArrayList<PlayerViewData> players = controller.getPlayers();
        updateAliveCounter(players);
        stagePanel.refreshTargetCards(players);
    }

    public void refreshPlayers(ArrayList<PlayerViewData> players) {
        updateAliveCounter(players);
        stagePanel.refreshTargetCards(players);
        chatPanel.updatePermissions();
    }

    public void refreshRoleAndControls() {
        matchRevealPanel.refreshRole();
        stagePanel.updateRoleDisplay();
        refreshControls();
    }

    public void refreshControls() {
        ArrayList<PlayerViewData> players = controller.getPlayers();
        updateAliveCounter(players);
        stagePanel.refreshTargetCards(players);
        chatPanel.updatePermissions();
    }

    public void updatePhase(GamePhase oldPhase, GamePhase next, int round, int durationSeconds) {
        applyPhaseTheme(next, round);
        stagePanel.onPhaseChanged(next, durationSeconds);
        chatPanel.applyPhaseTheme(next);
        chatPanel.selectChannelForPhase(next);
        chatPanel.updatePermissions();
        updateAliveCounter(controller.getPlayers());

        startDisplayTimer(durationSeconds);
        musicPlayer.playForPhase(next);

        if (pendingReveal && next == GamePhase.NIGHT) {
            pendingReveal = false;
            startMatchReveal();
        } else if (next == GamePhase.FINISHED) {
            stopRevealTimer();
            rootLayout.show(this, CARD_INGAME);
        }

        if (next == GamePhase.DAY_DISCUSSION && oldPhase == GamePhase.DAWN) {
            ArrayList<String> eventsCopy = new ArrayList<>(dawnEvents);
            dawnEvents.clear();
            String seerTarget = pendingSeerTarget;
            String seerRole = pendingSeerRole;
            pendingSeerTarget = null;
            pendingSeerRole = null;
            SwingUtilities.invokeLater(() -> {
                if (seerTarget != null && seerRole != null) {
                    openSeerDialog(seerTarget, seerRole, () -> {
                        if (controller.getCurrentPhase() == GamePhase.DAY_DISCUSSION) {
                            DawnResolutionDialog.show(this, eventsCopy);
                        }
                    });
                } else {
                    DawnResolutionDialog.show(this, eventsCopy);
                }
            });
        }
    }

    public void updateActionResult(boolean accepted, String message) {
        stagePanel.onActionResult(accepted, message);
    }

    public void updateVoteResult(boolean accepted, String message) {
        stagePanel.onVoteResult(accepted, message);
    }

    public void appendChatMessage(ChatChannel channel, String sender, String content) {
        chatPanel.appendMessage(channel, sender, content);
    }

    public void showSeerInspection(String targetName, String roleCode) {
        if (targetName == null || targetName.trim().isEmpty()) {
            return;
        }
        String safeTarget = targetName.trim();
        String safeRole = (roleCode == null || roleCode.trim().isEmpty()) ? "UNKNOWN" : roleCode.trim();
        String roleText = controller.displayRoleName(safeRole);
        chatPanel.appendMessage(ChatChannel.SYSTEM_LOG, "BISIKAN", "Role " + safeTarget + ": " + roleText + ".");

        if (controller.getCurrentPhase() == GamePhase.DAWN) {
            pendingSeerTarget = safeTarget;
            pendingSeerRole = safeRole;
            return;
        }
        SwingUtilities.invokeLater(() -> openSeerDialog(safeTarget, safeRole, null));
    }

    public void showPrivateNotice(String message) {
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        stagePanel.showToast(message, UiTheme.GAME_BRONZE_BRIGHT);
        chatPanel.appendMessage(ChatChannel.SYSTEM_LOG, "BISIKAN", message);
    }

    public void showElimination(int playerId, String cause, boolean blocked, String roleName) {
        if (blocked) {
            return;
        }
        PlayerViewData player = controller.findPlayerById(playerId);
        String name = player == null ? ("Pemain #" + playerId) : player.getName();
        String roleText = controller.displayRoleName(roleName);

        ArrayList<PlayerViewData> players = controller.getPlayers();
        updateAliveCounter(players);
        stagePanel.refreshTargetCards(players);
        chatPanel.appendMessage(ChatChannel.SYSTEM_LOG, "SISTEM", name + " gugur. Role: " + roleText);

        if (controller.getCurrentPhase() == GamePhase.DAWN) {
            dawnEvents.add(name + " gugur. Role: " + roleText + " (" + cause + ")");
        }
    }

    public void onLocalEliminated() {
        stagePanel.updateRoleDisplay();
        chatPanel.updatePermissions();
        chatPanel.selectGhostTab();
        stagePanel.showToast("Kamu telah gugur. Aksi dan voting dinonaktifkan. Tab Arwah kini terbuka.", UiTheme.GAME_GHOST);
        stagePanel.refreshTargetCards(controller.getPlayers());
    }

    public void addFinalRole(int playerId, String name, String roleName, String faction) {
        finalRoles.add("#" + playerId + " " + name + " - " + controller.displayRoleName(roleName) + " (" + faction + ")");
    }

    public void showMatchResult(String winner, String outcome) {
        stopTimers();
        pendingReveal = false;
        pendingSeerTarget = null;
        pendingSeerRole = null;
        closeActiveSeerDialog();
        rootLayout.show(this, CARD_INGAME);
        applyPhaseTheme(GamePhase.FINISHED, controller.getCurrentRound());
        stagePanel.onPhaseChanged(GamePhase.FINISHED, 0);
        chatPanel.applyPhaseTheme(GamePhase.FINISHED);
        chatPanel.updatePermissions();
        musicPlayer.playForOutcome(outcome);

        String title;
        if ("HERO_WIN".equals(outcome)) {
            title = "Kemenangan Hero";
        } else if ("VILLAIN_WIN".equals(outcome)) {
            title = "Kemenangan Villain";
        } else {
            title = "Pertandingan Seri";
        }

        String winnerText = (winner == null || "NONE".equals(winner)) ? "Tidak ada faksi pemenang" : winner;
        ArrayList<String> rolesCopy = new ArrayList<>(finalRoles);
        SwingUtilities.invokeLater(() ->
            RoleRevealResultDialog.show(this, title, winnerText, rolesCopy, () -> {
                musicPlayer.stop();
                controller.returnToLobby();
            })
        );
    }

    public void showStatus(String message) {
        stagePanel.showToast(message);
    }

    public void stopTimers() {
        if (displayTimer != null) {
            displayTimer.stop();
            displayTimer = null;
        }
        stopRevealTimer();
        stagePanel.stopToastTimer();
    }

    public void stopMusic() {
        musicPlayer.stop();
    }

    private void openSeerDialog(String targetName, String roleCode, Runnable onClose) {
        closeActiveSeerDialog();
        String roleText = controller.displayRoleName(roleCode);
        activeSeerDialog = SeerInspectionDialog.show(this, targetName, roleCode, roleText, () -> {
            activeSeerDialog = null;
            if (onClose != null) {
                onClose.run();
            }
        });
    }

    private void closeActiveSeerDialog() {
        if (activeSeerDialog != null) {
            activeSeerDialog.dispose();
            activeSeerDialog = null;
        }
    }

    // -----------------------------------------------------
    // Helper internal
    // -----------------------------------------------------

    private void startMatchReveal() {
        stopRevealTimer();
        matchRevealPanel.refreshRole();
        revealRemaining = REVEAL_SECONDS;
        matchRevealPanel.setCountdownSeconds(revealRemaining);
        rootLayout.show(this, CARD_REVEAL);

        revealTimer = new Timer(1000, e -> {
            revealRemaining--;
            if (revealRemaining <= 0) {
                stopRevealTimer();
                rootLayout.show(GamePanel.this, CARD_INGAME);
                revalidate();
                repaint();
                return;
            }
            matchRevealPanel.setCountdownSeconds(revealRemaining);
        });
        revealTimer.start();
    }

    private void stopRevealTimer() {
        if (revealTimer != null) {
            revealTimer.stop();
            revealTimer = null;
        }
    }

    private void startDisplayTimer(int seconds) {
        if (displayTimer != null) {
            displayTimer.stop();
        }
        remainingSeconds = Math.max(0, seconds);
        stagePanel.updateTimerText(remainingSeconds);
        if (remainingSeconds <= 0) {
            return;
        }
        displayTimer = new Timer(1000, e -> {
            if (remainingSeconds > 0) {
                remainingSeconds--;
                stagePanel.updateTimerText(remainingSeconds);
            } else {
                displayTimer.stop();
            }
        });
        displayTimer.start();
    }

    private void applyPhaseTheme(GamePhase phase, int round) {
        String phaseText = shortPhaseTitle(phase);
        String banner = round > 0 && phase != GamePhase.FINISHED && phase != GamePhase.LOBBY
            ? phaseText + " - RONDE " + round
            : phaseText;
        phaseBannerLabel.setText(banner);

        if (phase == GamePhase.DAWN) {
            headerSurface = UiTheme.GAME_SURFACE_DAWN;
            headerBorder = UiTheme.GAME_BORDER_DAY;
            headerAccent = UiTheme.GAME_BRONZE_BRIGHT;
            phaseBannerLabel.setIcon(UiTheme.loadIcon("phase_day.png", 20));
            inGameBackdrop.setPhase(phase);
        } else if (phase == GamePhase.DAY_DISCUSSION) {
            headerSurface = UiTheme.GAME_SURFACE_DAY;
            headerBorder = UiTheme.GAME_BORDER_DAY;
            headerAccent = UiTheme.GAME_BRONZE_BRIGHT;
            phaseBannerLabel.setIcon(UiTheme.loadIcon("phase_day.png", 20));
            inGameBackdrop.setPhase(phase);
        } else if (phase == GamePhase.DAY_VOTING) {
            headerSurface = UiTheme.GAME_SURFACE_DAY;
            headerBorder = UiTheme.GAME_BORDER_DAY;
            headerAccent = UiTheme.GAME_CRIMSON_BRIGHT;
            phaseBannerLabel.setIcon(UiTheme.loadIcon("vote.png", 20));
            inGameBackdrop.setPhase(phase);
        } else if (phase == GamePhase.FINISHED) {
            headerSurface = UiTheme.GAME_SURFACE_NIGHT;
            headerBorder = UiTheme.GAME_BORDER_ASH;
            headerAccent = UiTheme.GAME_BRONZE_BRIGHT;
            phaseBannerLabel.setIcon(UiTheme.loadIcon("victory_crest.png", 20));
            inGameBackdrop.setPhase(GamePhase.NIGHT);
        } else {
            headerSurface = UiTheme.GAME_SURFACE_NIGHT;
            headerBorder = UiTheme.GAME_BORDER_ASH;
            headerAccent = UiTheme.GAME_CRIMSON_BRIGHT;
            phaseBannerLabel.setIcon(UiTheme.loadIcon("phase_night.png", 20));
            inGameBackdrop.setPhase(GamePhase.NIGHT);
        }

        phaseBannerPill.setStyle(headerSurface, UiTheme.withAlpha(headerAccent, 160), 1.4f);
        aliveCounterPill.setStyle(headerSurface, headerBorder, 1.1f);
        audioToggleButton.setColors(headerSurface, new Color(54, 46, 54, 232), UiTheme.GAME_INPUT_BG, headerBorder, headerAccent);
    }

    private String shortPhaseTitle(GamePhase phase) {
        if (phase == null) {
            return "MENUNGGU";
        }
        switch (phase) {
            case NIGHT: return "FASE MALAM";
            case DAWN: return "FASE FAJAR";
            case DAY_DISCUSSION: return "SIDANG DESA";
            case DAY_VOTING: return "VOTING SIANG";
            case FINISHED: return "PERTANDINGAN SELESAI";
            default: return "MENUNGGU";
        }
    }

    private void updateAliveCounter(ArrayList<PlayerViewData> players) {
        int alive = 0;
        int total = 0;
        if (players != null) {
            for (PlayerViewData p : players) {
                if (p != null) {
                    total++;
                    if (p.isAlive()) {
                        alive++;
                    }
                }
            }
        }
        int denominator = total > 0 ? total : Math.max(12, controller.getMaxPlayers());
        aliveCounterLabel.setText(alive + "/" + denominator);
    }

    private static final class GameBackdropPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Image nightBg;
        private final Image dawnBg;
        private final Image dayBg;
        private GamePhase phase = GamePhase.NIGHT;

        private GameBackdropPanel() {
            this.nightBg = UiTheme.loadBackgroundImage("02-night-village-background.png");
            this.dawnBg = UiTheme.loadBackgroundImage("05-dawn-village-background.png");
            this.dayBg = UiTheme.loadBackgroundImage("03-day-village-background.png");
            setOpaque(true);
            setBackground(UiTheme.GAME_BG_OBSIDIAN);
        }

        private void setPhase(GamePhase phase) {
            this.phase = phase == null ? GamePhase.NIGHT : phase;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            int w = getWidth();
            int h = getHeight();

            Image active;
            Color topScrim;
            Color bottomScrim;
            if (phase == GamePhase.DAWN) {
                active = dawnBg;
                topScrim = new Color(18, 12, 14, 172);
                bottomScrim = new Color(10, 8, 10, 224);
            } else if (phase == GamePhase.DAY_DISCUSSION || phase == GamePhase.DAY_VOTING) {
                active = dayBg;
                topScrim = new Color(19, 15, 12, 178);
                bottomScrim = new Color(11, 9, 8, 228);
            } else {
                active = nightBg;
                topScrim = new Color(11, 10, 14, 184);
                bottomScrim = new Color(6, 5, 8, 232);
            }

            UiTheme.drawCoverImage(g, active, w, h);

            g.setPaint(new GradientPaint(0, 0, topScrim, 0, h, bottomScrim));
            g.fillRect(0, 0, w, h);
            g.dispose();
        }
    }
}
