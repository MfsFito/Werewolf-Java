// TIO

package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Kronik Desa: hanya menampilkan catatan, tidak menerima input. */
public final class FullGameLogDialog extends JDialog {

    private FullGameLogDialog(Window owner, String logText) {
        super(owner, "Kronik Desa", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("Kronik Desa");
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 22));

        JTextArea area = new JTextArea(logText == null ? "Belum ada catatan." : logText);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(new Color(31, 48, 80));
        area.setForeground(Color.WHITE);
        area.setFont(new Font("SansSerif", Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton close = new JButton("Tutup");
        close.addActionListener(e -> dispose());

        panel.add(title, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setContentPane(panel);
        setSize(560, 430);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, String logText) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        FullGameLogDialog dialog = new FullGameLogDialog(owner, logText);
        dialog.setVisible(true);
    }
}