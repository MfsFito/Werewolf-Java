package view.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.RoundedButton;
import view.UiTheme;

public final class RoleRevealResultDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private RoleRevealResultDialog(
            Window owner,
            String outcome,
            String winner,
            List<String> roleRows,
            Runnable onReturnToLobby
    ) {
        super(owner, "Hasil Pertandingan", Dialog.ModalityType.APPLICATION_MODAL);

        boolean villainWin = outcome != null && outcome.toLowerCase().contains("villain");
        boolean heroWin = outcome != null && outcome.toLowerCase().contains("hero");
        Color accent = villainWin
            ? UiTheme.GAME_CRIMSON_BRIGHT
            : (heroWin ? UiTheme.GAME_SAGE : UiTheme.GAME_BRONZE_BRIGHT);
        Color buttonBg = villainWin
            ? UiTheme.GAME_CRIMSON
            : (heroWin ? UiTheme.GAME_SAGE_DEEP : UiTheme.GAME_BRONZE_DEEP);

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(UiTheme.GAME_SURFACE_SOLID);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(accent, 1),
            new EmptyBorder(22, 24, 20, 24)
        ));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel crest = new JLabel(UiTheme.loadIcon("victory_crest.png", 52), SwingConstants.CENTER);
        crest.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel(outcome == null ? "Hasil Pertandingan" : outcome, SwingConstants.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setForeground(accent);
        title.setFont(UiTheme.displayFont(Font.BOLD, 24));

        JLabel winnerLabel = new JLabel("Pemenang: " + (winner == null ? "-" : winner), SwingConstants.CENTER);
        winnerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        winnerLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        winnerLabel.setFont(UiTheme.uiFont(Font.BOLD, 13));

        header.add(crest);
        header.add(Box.createVerticalStrut(8));
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(winnerLabel);

        JTextArea roles = new JTextArea();
        roles.setEditable(false);
        roles.setLineWrap(true);
        roles.setWrapStyleWord(true);
        roles.setBackground(UiTheme.GAME_INPUT_BG);
        roles.setForeground(UiTheme.GAME_TEXT_BONE);
        roles.setFont(UiTheme.uiFont(Font.PLAIN, 13));
        roles.setBorder(new EmptyBorder(12, 14, 12, 14));

        if (roleRows == null || roleRows.isEmpty()) {
            roles.setText("Pengungkapan role belum diterima dari Host.");
        } else {
            StringBuilder text = new StringBuilder("PENGUNGKAPAN ROLE\n\n");
            for (String row : roleRows) {
                text.append("- ").append(row).append("\n");
            }
            roles.setText(text.toString().trim());
        }
        roles.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(roles);
        scroll.setBorder(new LineBorder(UiTheme.GAME_BORDER_ASH, 1));
        scroll.getViewport().setBackground(UiTheme.GAME_INPUT_BG);
        UiTheme.applyThinScrollBar(scroll, accent, UiTheme.GAME_INPUT_BG);

        RoundedButton close = new RoundedButton("Kembali ke Lobby");
        close.setColors(buttonBg, accent, UiTheme.GAME_INPUT_BG, accent, UiTheme.GAME_TEXT_BONE);
        close.setFont(UiTheme.displayFont(Font.BOLD, 13));
        close.addActionListener(e -> {
            dispose();
            if (onReturnToLobby != null) {
                onReturnToLobby.run();
            }
        });

        panel.add(header, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setUndecorated(true);
        setContentPane(panel);
        setSize(520, 470);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, String outcome, String winner, List<String> roleRows) {
        show(parent, outcome, winner, roleRows, null);
    }

    public static void show(
            Component parent,
            String outcome,
            String winner,
            List<String> roleRows,
            Runnable onReturnToLobby
    ) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        RoleRevealResultDialog dialog = new RoleRevealResultDialog(owner, outcome, winner, roleRows, onReturnToLobby);
        dialog.setVisible(true);
    }
}
