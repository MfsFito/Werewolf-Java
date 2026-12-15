// TIO

package view.dialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Dialog untuk memasukkan kode room. Koneksi IP/port dilakukan sebelum masuk Lobby. */
public final class CreateJoinRoomDialog extends JDialog {

    private String roomCode;
    private final JTextField codeField;
    private final JLabel errorLabel;

    private CreateJoinRoomDialog(Window owner) {
        super(owner, "Gabung Room", Dialog.ModalityType.APPLICATION_MODAL);
        roomCode = null;

        JPanel panel = new JPanel();
        panel.setBackground(new Color(23, 37, 65));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Gerbang Desa");
        title.setForeground(new Color(230, 177, 83));
        title.setFont(new Font("Georgia", Font.BOLD, 21));

        JLabel description = new JLabel("Masukkan kode room dari Host.");
        description.setForeground(Color.WHITE);

        codeField = new JTextField(12);
        errorLabel = new JLabel(" ");
        errorLabel.setForeground(new Color(235, 115, 115));
        errorLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        codeField.setFont(new Font("Monospaced", Font.BOLD, 18));
        codeField.setHorizontalAlignment(JTextField.CENTER);

        JButton cancel = new JButton("Batal");
        JButton join = new JButton("Gabung");

        cancel.addActionListener(e -> dispose());
        join.addActionListener(e -> {
            String value = codeField.getText().trim();
            if (value.length() != 6 || !value.matches("\\d{6}")) {
                errorLabel.setText("Kode room harus terdiri dari 6 angka.");
                return;
            }
            roomCode = value;
            dispose();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(join);

        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(description);
        panel.add(Box.createVerticalStrut(12));
        panel.add(codeField);
        panel.add(errorLabel);
        panel.add(Box.createVerticalStrut(12));
        panel.add(actions);

        setUndecorated(true);
        setContentPane(panel);
        pack();
        setLocationRelativeTo(owner);
    }

    public static String askRoomCode(Component parent) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        CreateJoinRoomDialog dialog = new CreateJoinRoomDialog(owner);
        dialog.setVisible(true);
        return dialog.roomCode;
    }
}