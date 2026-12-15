// TIO

package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Dialog konfirmasi sederhana, tanpa dependensi library tambahan. */
public final class ConfirmActionDialog extends JDialog {

    private boolean confirmed;

    private ConfirmActionDialog(Window owner, String title, String message) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        this.confirmed = false;

        JPanel content = new JPanel();
        content.setBackground(new Color(23, 37, 65));
        content.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 177, 83), 2),
            new EmptyBorder(18, 20, 18, 20)
        ));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(new Color(230, 177, 83));
        titleLabel.setFont(new Font("Georgia", Font.BOLD, 20));

        JLabel messageLabel = new JLabel("<html><div style='width:300px'>" + message + "</div></html>");
        messageLabel.setForeground(Color.WHITE);
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JButton cancelButton = new JButton("Kembali");
        JButton confirmButton = new JButton("Ya, Lanjutkan");
        style(cancelButton);
        style(confirmButton);

        cancelButton.addActionListener(e -> dispose());
        confirmButton.addActionListener(e -> {
            confirmed = true;
            dispose();
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(confirmButton);

        content.add(titleLabel);
        content.add(Box.createVerticalStrut(12));
        content.add(messageLabel);
        content.add(Box.createVerticalStrut(18));
        content.add(buttons);

        setUndecorated(true);
        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }

    public static boolean show(Component parent, String title, String message) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        ConfirmActionDialog dialog = new ConfirmActionDialog(owner, title, message);
        dialog.setVisible(true);
        return dialog.confirmed;
    }

    private static void style(JButton button) {
        button.setBackground(new Color(47, 66, 103));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(8, 12, 8, 12));
    }
}