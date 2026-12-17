// TIO

package view.page;

import controller.ClientController;
import view.PlayerViewData;
import view.UiTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Panel roster pemain di sisi kiri GamePanel.
 */
class GameRosterPanel extends JPanel {

    private final ClientController controller;
    private final DefaultListModel<PlayerViewData> rosterModel = new DefaultListModel<>();
    private final JList<PlayerViewData> rosterList = new JList<>(rosterModel);
    private final JLabel aliveCountLabel;
    private final JLabel eliminatedCountLabel;
    private final JLabel roundCountLabel;

    private boolean showEliminated;
    private ArrayList<PlayerViewData> latestPlayers = new ArrayList<>();

    GameRosterPanel(ClientController controller) {
        this.controller = controller;

        setLayout(new BorderLayout(8, 8));
        setBackground(UiTheme.NIGHT_PANEL);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel title = UiTheme.heading("Warga Desa");

        JToggleButton livingToggle = new JToggleButton("Hidup");
        JToggleButton eliminatedToggle = new JToggleButton("Gugur");
        ButtonGroup group = new ButtonGroup();
        group.add(livingToggle);
        group.add(eliminatedToggle);
        livingToggle.setSelected(true);
        UiTheme.styleToggle(livingToggle);
        UiTheme.styleToggle(eliminatedToggle);

        JPanel filters = new JPanel(new GridLayout(1, 2, 5, 0));
        filters.setOpaque(false);
        filters.add(livingToggle);
        filters.add(eliminatedToggle);

        JPanel top = new JPanel(new BorderLayout(5, 8));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(filters, BorderLayout.SOUTH);

        rosterList.setBackground(UiTheme.NIGHT_CARD);
        rosterList.setForeground(UiTheme.TEXT);
        rosterList.setSelectionBackground(UiTheme.GAME_CRIMSON_CARD);
        rosterList.setSelectionForeground(UiTheme.GAME_TEXT_BONE);
        rosterList.setFixedCellHeight(54);
        rosterList.setCellRenderer(new RosterRenderer());

        JScrollPane scroll = new JScrollPane(rosterList);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.NIGHT_CARD);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        UiTheme.applyThinScrollBar(scroll, new Color(92, 82, 94, 180), new Color(0, 0, 0, 0));

        aliveCountLabel = UiTheme.bodyLabel("Pemain Hidup: 0", UiTheme.GREEN);
        eliminatedCountLabel = UiTheme.bodyLabel("Pemain Gugur: 0", UiTheme.RED);
        roundCountLabel = UiTheme.bodyLabel("Ronde: 0", UiTheme.MUTED);

        JPanel summary = UiTheme.cardPanel(UiTheme.NIGHT_CARD);
        summary.setLayout(new GridLayout(3, 1, 4, 4));
        summary.setBorder(new EmptyBorder(9, 10, 9, 10));
        summary.add(aliveCountLabel);
        summary.add(eliminatedCountLabel);
        summary.add(roundCountLabel);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);

        livingToggle.addActionListener(e -> {
            showEliminated = false;
            rebuildList();
        });
        eliminatedToggle.addActionListener(e -> {
            showEliminated = true;
            rebuildList();
        });
    }

    void updatePlayers(ArrayList<PlayerViewData> players, int round) {
        this.latestPlayers = players == null ? new ArrayList<>() : new ArrayList<>(players);
        roundCountLabel.setText("Ronde: " + round);
        rebuildList();
    }

    void updateRound(int round) {
        roundCountLabel.setText("Ronde: " + round);
    }

    private void rebuildList() {
        rosterModel.clear();
        int alive = 0;
        for (PlayerViewData player : latestPlayers) {
            if (player.isAlive()) {
                alive++;
            }
            if (showEliminated != !player.isAlive()) {
                continue;
            }
            rosterModel.addElement(player);
        }

        aliveCountLabel.setText("Pemain Hidup: " + alive);
        eliminatedCountLabel.setText("Pemain Gugur: " + (latestPlayers.size() - alive));
    }

    private class RosterRenderer extends JPanel implements ListCellRenderer<PlayerViewData> {
        private final JLabel avatar = new JLabel("", SwingConstants.CENTER);
        private final JLabel name = new JLabel();
        private final JLabel status = new JLabel();

        private RosterRenderer() {
            setLayout(new BorderLayout(8, 3));
            setBorder(new EmptyBorder(6, 8, 6, 8));
            avatar.setPreferredSize(new Dimension(36, 36));
            avatar.setOpaque(true);
            avatar.setBackground(UiTheme.GAME_CARD_HOVER);
            avatar.setForeground(UiTheme.GAME_TEXT_BONE);
            add(avatar, BorderLayout.WEST);

            JPanel labels = new JPanel();
            labels.setOpaque(false);
            labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
            name.setForeground(UiTheme.TEXT);
            name.setFont(UiTheme.uiFont(Font.BOLD, 12));
            status.setForeground(UiTheme.MUTED);
            status.setFont(UiTheme.uiFont(Font.PLAIN, 10));
            labels.add(name);
            labels.add(Box.createVerticalStrut(3));
            labels.add(status);
            add(labels, BorderLayout.CENTER);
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
                status.setText("");
                avatar.setIcon(null);
                avatar.setText("");
                return this;
            }

            boolean revealRole = !value.isAlive() || value.getId() == controller.getPlayerId();
            ImageIcon avatarIcon = UiTheme.loadPlayerAvatar(value, revealRole);
            avatar.setIcon(avatarIcon);
            avatar.setText(avatarIcon == null
                ? (value.getName().isEmpty() ? "?" : value.getName().substring(0, 1).toUpperCase())
                : "");
            name.setText(String.format("#%02d %s%s", value.getId(), value.getName(), value.isHost() ? " [HOST]" : ""));
            String roleText = revealRole ? controller.displayRoleName(value.getRole()) : "Peran Tersembunyi";
            status.setText((value.isAlive() ? "Hidup" : "Gugur") + " | " + value.getConnection() + " | " + roleText);
            setBackground(selected ? UiTheme.GAME_CRIMSON_CARD : UiTheme.NIGHT_CARD);
            return this;
        }
    }
}
