// TIO

package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** Layar hasil akhir dan pengungkapan role setelah pertandingan selesai. */
public final class RoleRevealResultDialog extends JDialog {

    private RoleRevealResultDialog(Window owner, String outcome, String winner, List<String> roleRows) {
        super(owner, "Hasil Pertandingan", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel(outcome, SwingConstants.CENTER);
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 24));

        JLabel winnerLabel = new JLabel("Pemenang: " + winner, SwingConstants.CENTER);
        winnerLabel.setForeground(Color.WHITE);
        winnerLabel.setFont(new Font("SansSerif", Font.BOLD, 14));

        JTextArea roles = new JTextArea();
        roles.setEditable(false);
        roles.setBackground(new Color(31, 48, 80));
        roles.setForeground(Color.WHITE);
        roles.setFont(new Font("SansSerif", Font.PLAIN, 13));
        roles.setBorder(new EmptyBorder(10, 10, 10, 10));

        if (roleRows == null || roleRows.isEmpty()) {
            roles.setText("Pengungkapan role belum diterima dari Host.");
        } else {
            StringBuilder text = new StringBuilder("Pengungkapan Role\n\n");
            for (String row : roleRows) {
                text.append("• ").append(row).append("\n");
            }
            roles.setText(text.toString());
        }

        JButton close = new JButton("Kembali ke Lobby");
        close.addActionListener(e -> dispose());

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
        Window owner = SwingUtilities.getWindowAncestor(parent);
        RoleRevealResultDialog dialog = new RoleRevealResultDialog(owner, outcome, winner, roleRows);
        dialog.setVisible(true);
    }
}