package view.dialog;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.RoundedButton;
import view.UiTheme;

public final class CreateJoinRoomDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private String roomCode;
    private final JTextField codeField;
    private final JLabel errorLabel;

    private CreateJoinRoomDialog(Window owner) {
        super(owner, "Gabung Room", Dialog.ModalityType.APPLICATION_MODAL);
        roomCode = null;

        JPanel panel = new JPanel();
        panel.setBackground(UiTheme.GAME_SURFACE_SOLID);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.GAME_BRONZE, 1),
            new EmptyBorder(20, 22, 18, 22)
        ));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Gerbang Desa", UiTheme.loadAppIcon(28), JLabel.LEFT);
        title.setIconTextGap(10);
        title.setForeground(UiTheme.GAME_BRONZE_BRIGHT);
        title.setFont(UiTheme.displayFont(Font.BOLD, 21));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel("Masukkan kode room dari Host.");
        description.setForeground(UiTheme.GAME_TEXT_FOG);
        description.setFont(UiTheme.uiFont(Font.PLAIN, 13));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        codeField = new JTextField(12);
        UiTheme.styleAuthInput(codeField);
        codeField.setFont(UiTheme.monoFont(Font.BOLD, 18));
        codeField.setHorizontalAlignment(JTextField.CENTER);
        codeField.setAlignmentX(Component.LEFT_ALIGNMENT);

        errorLabel = new JLabel(" ");
        errorLabel.setForeground(UiTheme.GAME_CRIMSON_BRIGHT);
        errorLabel.setFont(UiTheme.uiFont(Font.PLAIN, 11));
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedButton cancel = new RoundedButton("Batal");
        cancel.applySecondaryColors();
        RoundedButton join = new RoundedButton("Gabung");
        join.applyPrimaryColors();
        join.setFont(UiTheme.displayFont(Font.BOLD, 12));

        cancel.addActionListener(e -> dispose());
        Runnable submit = () -> {
            String value = codeField.getText().trim();
            if (value.isEmpty()) {
                errorLabel.setText("Kode room wajib diisi.");
                return;
            }
            roomCode = value;
            dispose();
        };
        join.addActionListener(e -> submit.run());
        codeField.addActionListener(e -> submit.run());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(cancel);
        actions.add(join);

        panel.add(title);
        panel.add(Box.createVerticalStrut(6));
        panel.add(description);
        panel.add(Box.createVerticalStrut(12));
        panel.add(codeField);
        panel.add(Box.createVerticalStrut(4));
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
