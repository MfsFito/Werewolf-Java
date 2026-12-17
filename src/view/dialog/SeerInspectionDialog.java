package view.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.RoundedButton;
import view.UiTheme;

public final class SeerInspectionDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private SeerInspectionDialog(
            Window owner,
            String targetName,
            String roleCode,
            String roleDisplayName,
            Runnable onClose
    ) {
        super(owner, "Hasil Penglihatan", Dialog.ModalityType.MODELESS);

        String safeTarget = (targetName == null || targetName.trim().isEmpty()) ? "Pemain" : targetName.trim();
        String safeRole = (roleDisplayName == null || roleDisplayName.trim().isEmpty())
            ? "Tidak Diketahui"
            : roleDisplayName.trim();

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(new Color(24, 20, 26));
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.GAME_BRONZE, 1, false),
            new EmptyBorder(20, 24, 18, 24)
        ));

        JLabel title = new JLabel("Hasil Penglihatan", UiTheme.loadRoleAvatar("SEER", 24), SwingConstants.CENTER);
        title.setIconTextGap(10);
        title.setForeground(UiTheme.GAME_TEXT_BONE);
        title.setFont(UiTheme.displayFont(Font.BOLD, 22));

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel subtitle = new JLabel("Hasil pemeriksaan malam terhadap", SwingConstants.CENTER);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setForeground(UiTheme.GAME_TEXT_FOG);
        subtitle.setFont(UiTheme.uiFont(Font.PLAIN, 12));

        JLabel targetLabel = new JLabel(safeTarget, SwingConstants.CENTER);
        targetLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        targetLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        targetLabel.setFont(UiTheme.displayFont(Font.BOLD, 18));

        JPanel roleCard = new JPanel();
        roleCard.setBackground(new Color(18, 15, 20));
        roleCard.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.GAME_BORDER_ASH, 1, false),
            new EmptyBorder(16, 24, 16, 24)
        ));
        roleCard.setLayout(new BoxLayout(roleCard, BoxLayout.Y_AXIS));
        roleCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel avatar = new JLabel(UiTheme.loadRoleAvatar(roleCode, 72), SwingConstants.CENTER);
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel roleLabel = new JLabel(safeRole, SwingConstants.CENTER);
        roleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        roleLabel.setForeground(UiTheme.GAME_BRONZE_BRIGHT);
        roleLabel.setFont(UiTheme.displayFont(Font.BOLD, 21));

        roleCard.add(avatar);
        roleCard.add(Box.createVerticalStrut(10));
        roleCard.add(roleLabel);

        JLabel note = new JLabel("Informasi ini hanya terlihat olehmu.", SwingConstants.CENTER);
        note.setAlignmentX(Component.CENTER_ALIGNMENT);
        note.setForeground(UiTheme.GAME_TEXT_DIM);
        note.setFont(UiTheme.uiFont(Font.ITALIC, 11));

        body.add(subtitle);
        body.add(Box.createVerticalStrut(4));
        body.add(targetLabel);
        body.add(Box.createVerticalStrut(14));
        body.add(roleCard);
        body.add(Box.createVerticalStrut(12));
        body.add(note);

        RoundedButton close = new RoundedButton("Tutup");
        close.applyBronzeColors();
        close.setFont(UiTheme.displayFont(Font.BOLD, 13));
        close.addActionListener(e -> {
            dispose();
            if (onClose != null) {
                onClose.run();
            }
        });

        panel.add(title, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setUndecorated(true);
        setContentPane(panel);
        setSize(400, 340);
        setLocationRelativeTo(owner);
    }

    public static SeerInspectionDialog show(
            Component parent,
            String targetName,
            String roleCode,
            String roleDisplayName,
            Runnable onClose
    ) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        SeerInspectionDialog dialog = new SeerInspectionDialog(owner, targetName, roleCode, roleDisplayName, onClose);
        dialog.setVisible(true);
        return dialog;
    }
}
