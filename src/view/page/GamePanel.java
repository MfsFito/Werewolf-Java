// TIO

package view.page;

import controller.ClientController;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import view.PlayerViewData;
import view.UiTheme;
import view.dialog.DawnResolutionDialog;
import view.dialog.FullGameLogDialog;
import view.dialog.RoleRevealResultDialog;

public class GamePanel extends JPanel {

    private final ClientController controller;
    private final GameRosterPanel rosterPanel;
    private final GameStagePanel stagePanel;
    private final GameChatPanel chatPanel;

    private final ArrayList<String> dawnEvents = new ArrayList<>();
    private final ArrayList<String> finalRoles = new ArrayList<>();

    private Timer displayTimer;
    private int remainingSeconds;

    public GamePanel(ClientController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("ClientController tidak boleh null.");
        }
        this.controller = controller;
        this.rosterPanel = new GameRosterPanel(controller);
        this.stagePanel = new GameStagePanel(controller, () -> openFullLog());
        this.chatPanel = new GameChatPanel(controller, () -> stagePanel.showToast("Kronik hanya dapat dibaca."));
        controller.setGamePanel(this);

        buildUI();
        refreshControls();
    }

    private void buildUI() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UiTheme.NIGHT_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        rosterPanel.setPreferredSize(new Dimension(235, 0));
        chatPanel.setPreferredSize(new Dimension(285, 0));

        add(rosterPanel, BorderLayout.WEST);
        add(stagePanel, BorderLayout.CENTER);
        add(chatPanel, BorderLayout.EAST);
    }

    public void resetForNewMatch() {
        stopTimers();
        dawnEvents.clear();
        finalRoles.clear();
        chatPanel.clearAll();
        stagePanel.clearSelectedTarget();
        stagePanel.updateRoleDisplay();
        refreshControls();
    }

    public void setLocalPlayerId(int playerId) {
        refreshControls();
    }

    public void beginPlayerSnapshot() {
        rosterPanel.updatePlayers(controller.getPlayers(), controller.getCurrentRound());
        stagePanel.refreshTargetCards(controller.getPlayers());
    }

    public void refreshPlayers(ArrayList<PlayerViewData> players) {
        rosterPanel.updatePlayers(players, controller.getCurrentRound());
        stagePanel.refreshTargetCards(players);
        chatPanel.updatePermissions();
    }

    public void refreshRoleAndControls() {
        stagePanel.updateRoleDisplay();
        if (controller.getCurrentPhase() == GamePhase.NIGHT) {
            stagePanel.showStageForPhase(GamePhase.NIGHT);
        }
        refreshControls();
    }

    public void refreshControls() {
        stagePanel.refreshTargetCards(controller.getPlayers());
        chatPanel.updatePermissions();
    }

    public void updatePhase(GamePhase oldPhase, GamePhase next, int round, int durationSeconds) {
        stagePanel.clearSelectedTarget();
        stagePanel.updateHeader(next, round);
        rosterPanel.updateRound(round);

        boolean day = next == GamePhase.DAWN
            || next == GamePhase.DAY_DISCUSSION
            || next == GamePhase.DAY_VOTING;
        setBackground(day ? UiTheme.DAY_BG : UiTheme.NIGHT_BG);

        stagePanel.updateRoleDisplay();
        stagePanel.showStageForPhase(next);
        startDisplayTimer(durationSeconds);
        refreshControls();

        if (next == GamePhase.DAY_DISCUSSION && oldPhase == GamePhase.DAWN) {
            ArrayList<String> eventsCopy = new ArrayList<>(dawnEvents);
            dawnEvents.clear();
            // Dialog dibuka lewat invokeLater agar timer dan transisi fase tidak terblokir.
            SwingUtilities.invokeLater(() -> DawnResolutionDialog.show(this, eventsCopy));
        }
    }

    public void updateActionResult(boolean accepted, String message) {
        if (!accepted) {
            stagePanel.clearSelectedTarget();
        }
        stagePanel.showToast(message == null
            ? (accepted ? "Aksi diterima Host." : "Aksi ditolak Host.")
            : message);
        refreshControls();
    }

    public void updateVoteResult(boolean accepted, String message) {
        if (!accepted && !controller.hasDayVote()) {
            stagePanel.clearSelectedTarget();
        }
        stagePanel.showToast(message == null
            ? (accepted ? "Voting diterima Host." : "Voting ditolak Host.")
            : message);
        refreshControls();
    }

    public void appendChatMessage(ChatChannel channel, String sender, String content) {
        chatPanel.appendMessage(channel, sender, content);
    }

    public void showPrivateNotice(String message) {
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        stagePanel.showToast(message);
        chatPanel.appendMessage(ChatChannel.SYSTEM_LOG, "BISIKAN", message);
    }

    public void showElimination(int playerId, String cause, boolean blocked, String roleName) {
        if (blocked) {
            return;
        }
        PlayerViewData player = controller.findPlayerById(playerId);
        String name = player == null ? ("Pemain #" + playerId) : player.getName();
        String roleText = controller.displayRoleName(roleName);

        rosterPanel.updatePlayers(controller.getPlayers(), controller.getCurrentRound());
        stagePanel.refreshTargetCards(controller.getPlayers());
        chatPanel.appendMessage(ChatChannel.SYSTEM_LOG, "KRONIK", name + " gugur. Role: " + roleText);

        if (controller.getCurrentPhase() == GamePhase.DAWN) {
            dawnEvents.add(name + " gugur. Role: " + roleText + " (" + cause + ")");
        }
    }

    public void onLocalEliminated() {
        chatPanel.updatePermissions();
        chatPanel.selectGhostTab();
        stagePanel.showToast("Kamu telah gugur. Aksi dan voting dinonaktifkan. Ghost Chat tetap tersedia.");
        stagePanel.refreshTargetCards(controller.getPlayers());
    }

    public void addFinalRole(int playerId, String name, String roleName, String faction) {
        finalRoles.add("#" + playerId + " " + name + " - " + controller.displayRoleName(roleName) + " (" + faction + ")");
    }

    public void showMatchResult(String winner, String outcome) {
        stopTimers();
        stagePanel.updateHeader(GamePhase.FINISHED, controller.getCurrentRound());
        stagePanel.showStageForPhase(GamePhase.FINISHED);
        chatPanel.updatePermissions();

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
            RoleRevealResultDialog.show(this, title, winnerText, rolesCopy, () -> controller.returnToLobby())
        );
    }

    public void showStatus(String message) {
        stagePanel.showToast(message);
    }

    public void stopTimers() {
        if (displayTimer != null) {
            displayTimer.stop();
        }
        stagePanel.stopToastTimer();
    }

    private void startDisplayTimer(int seconds) {
        if (displayTimer != null) {
            displayTimer.stop();
        }
        remainingSeconds = Math.max(0, seconds);
        stagePanel.updateTimerText(remainingSeconds);

        if (seconds <= 0) {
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

    private void openFullLog() {
        FullGameLogDialog.show(this, chatPanel.getSystemLogText());
    }
}
