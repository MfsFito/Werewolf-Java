// TIO

package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** Menampilkan ringkasan hasil resolusi malam. */
public final class DawnResolutionDialog extends JDialog {

    private DawnResolutionDialog(Window owner, List<String> events) {
        super(owner, "Fajar Menyingsing", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(35, 30, 27));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Fajar Menyingsing", SwingConstants.CENTER);
        title.setForeground(new Color(242, 190, 105));
        title.setFont(new Font("Georgia", Font.BOLD, 25));

        JTextArea details = new JTextArea();
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setBackground(new Color(55, 43, 35));
        details.setForeground(new Color(255, 244, 221));
        details.setFont(new Font("SansSerif", Font.PLAIN, 13));
        details.setBorder(new EmptyBorder(12, 12, 12, 12));

        if (events == null || events.isEmpty()) {
            details.setText("Malam berlalu tanpa ada warga yang tereliminasi.");
        } else {
            StringBuilder text = new StringBuilder();
            for (String event : events) {
                text.append("• ").append(event).append("\n\n");
            }
            details.setText(text.toString());
        }

        JButton close = new JButton("Lanjut ke Diskusi Desa");
        close.addActionListener(e -> dispose());

        panel.add(title, BorderLayout.NORTH);
        panel.add(new JScrollPane(details), BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setContentPane(panel);
        setSize(480, 340);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, List<String> events) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        DawnResolutionDialog dialog = new DawnResolutionDialog(owner, events);
        dialog.setVisible(true);
    }
}