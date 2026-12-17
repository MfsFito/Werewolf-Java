package view.dialog;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.RoundedButton;
import view.UiTheme;

public final class ConfirmActionDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private boolean confirmed;

    private ConfirmActionDialog(Window owner, String title, String message) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        this.confirmed = false;

        JPanel content = new JPanel();
        content.setBackground(UiTheme.GAME_SURFACE_SOLID);
        content.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.GAME_CRIMSON_BRIGHT, 1, false),
            new EmptyBorder(20, 22, 18, 22)
        ));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        titleLabel.setFont(UiTheme.displayFont(Font.BOLD, 19));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel messageLabel = new JLabel(
            "<html><div style='width:320px;line-height:1.35'>" + UiTheme.escapeHtml(message) + "</div></html>"
        );
        messageLabel.setForeground(UiTheme.GAME_TEXT_FOG);
        messageLabel.setFont(UiTheme.uiFont(Font.PLAIN, 13));
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedButton cancelButton = new RoundedButton("Kembali");
        cancelButton.applySecondaryColors();
        RoundedButton confirmButton = new RoundedButton("Ya, Lanjutkan");
        confirmButton.applyPrimaryColors();

        cancelButton.addActionListener(e -> dispose());
        confirmButton.addActionListener(e -> {
            confirmed = true;
            dispose();
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(cancelButton);
        buttons.add(confirmButton);

        content.add(titleLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(messageLabel);
        content.add(Box.createVerticalStrut(20));
        content.add(buttons);

        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(content);
        getRootPane().registerKeyboardAction(
            e -> dispose(),
            KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        pack();
        setLocationRelativeTo(owner);
    }

    public static boolean show(Component parent, String title, String message) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        ConfirmActionDialog dialog = new ConfirmActionDialog(owner, title, message);
        dialog.setVisible(true);
        return dialog.confirmed;
    }
}
