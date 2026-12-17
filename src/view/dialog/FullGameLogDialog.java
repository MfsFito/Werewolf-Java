package view.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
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

public final class FullGameLogDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private FullGameLogDialog(Window owner, String logText) {
        super(owner, "Kronik Desa", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UiTheme.GAME_SURFACE_SOLID);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.GAME_BORDER_ASH, 1),
            new EmptyBorder(18, 20, 16, 20)
        ));

        JLabel title = new JLabel("Kronik Desa", UiTheme.loadIcon("chronicle.png", 24), SwingConstants.LEFT);
        title.setIconTextGap(10);
        title.setForeground(UiTheme.GAME_TEXT_BONE);
        title.setFont(UiTheme.displayFont(Font.BOLD, 21));

        String safeLog = (logText == null || logText.trim().isEmpty()) ? "Belum ada catatan kejadian." : logText.trim();
        JTextArea area = new JTextArea(safeLog);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(UiTheme.GAME_INPUT_BG);
        area.setForeground(UiTheme.GAME_TEXT_FOG);
        area.setFont(UiTheme.uiFont(Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(12, 14, 12, 14));
        area.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(new LineBorder(UiTheme.GAME_BORDER_ASH, 1));
        scroll.getViewport().setBackground(UiTheme.GAME_INPUT_BG);
        UiTheme.applyThinScrollBar(scroll, new Color(96, 86, 98), UiTheme.GAME_INPUT_BG);

        RoundedButton close = new RoundedButton("Tutup");
        close.applySecondaryColors();
        close.addActionListener(e -> dispose());

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setUndecorated(true);
        setContentPane(panel);
        setSize(560, 420);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, String logText) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        FullGameLogDialog dialog = new FullGameLogDialog(owner, logText);
        dialog.setVisible(true);
    }
}
