// TIO

package view.dialog;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class RoleRevealResultDialog extends JDialog {

    private RoleRevealResultDialog(
            Window owner,
            String outcome,
            String winner,
            List<String> roleRows,
            Runnable onReturnToLobby
    ) {
        super(owner, "Hasil Pertandingan", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel(outcome == null ? "Hasil Pertandingan" : outcome, SwingConstants.CENTER);
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 24));

        JLabel winnerLabel = new JLabel("Pemenang: " + (winner == null ? "-" : winner), SwingConstants.CENTER);
        winnerLabel.setForeground(Color.WHITE);
        winnerLabel.setFont(new Font("SansSerif", Font.BOLD, 14));

        JTextArea roles = new JTextArea();
        roles.setEditable(false);
        roles.setLineWrap(true);
        roles.setWrapStyleWord(true);
        roles.setBackground(new Color(31, 48, 80));
        roles.setForeground(Color.WHITE);
        roles.setFont(new Font("SansSerif", Font.PLAIN, 13));
        roles.setBorder(new EmptyBorder(10, 10, 10, 10));

        if (roleRows == null || roleRows.isEmpty()) {
            roles.setText("Pengungkapan role belum diterima dari Host.");
        } else {
            StringBuilder text = new StringBuilder("Pengungkapan Role\n\n");
            for (String row : roleRows) {
                text.append("- ").append(row).append("\n");
            }
            roles.setText(text.toString());
        }
        roles.setCaretPosition(0);

        JButton close = new JButton("Kembali ke Lobby");
        close.addActionListener(e -> {
            dispose();
            if (onReturnToLobby != null) {
                onReturnToLobby.run();
            }
        });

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