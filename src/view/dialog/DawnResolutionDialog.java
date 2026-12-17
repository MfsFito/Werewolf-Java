package view.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.util.List;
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

public final class DawnResolutionDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private DawnResolutionDialog(Window owner, List<String> events) {
        super(owner, "Fajar Menyingsing", Dialog.ModalityType.MODELESS);

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(new Color(28, 22, 19));
        panel.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UiTheme.GAME_BRONZE, 1, false),
            new EmptyBorder(20, 22, 18, 22)
        ));

        JLabel title = new JLabel("Fajar Menyingsing", UiTheme.loadIcon("phase_day.png", 26), SwingConstants.CENTER);
        title.setIconTextGap(10);
        title.setForeground(UiTheme.GAME_TEXT_BONE);
        title.setFont(UiTheme.displayFont(Font.BOLD, 23));

        JTextArea details = new JTextArea();
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setBackground(new Color(20, 16, 14));
        details.setForeground(UiTheme.GAME_TEXT_BONE);
        details.setFont(UiTheme.uiFont(Font.PLAIN, 13));
        details.setBorder(new EmptyBorder(12, 14, 12, 14));

        if (events == null || events.isEmpty()) {
            details.setText("Malam berlalu tenang tanpa ada warga yang tereliminasi.");
        } else {
            StringBuilder text = new StringBuilder();
            for (String event : events) {
                text.append("- ").append(event).append("\n\n");
            }
            details.setText(text.toString().trim());
        }
        details.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(details);
        scroll.setBorder(new LineBorder(UiTheme.GAME_BORDER_DAY, 1));
        scroll.getViewport().setBackground(details.getBackground());
        UiTheme.applyThinScrollBar(scroll, UiTheme.GAME_BRONZE, new Color(20, 16, 14));

        RoundedButton close = new RoundedButton("Lanjut ke Sidang Desa");
        close.applyBronzeColors();
        close.setFont(UiTheme.displayFont(Font.BOLD, 13));
        close.addActionListener(e -> dispose());

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(close, BorderLayout.SOUTH);

        setUndecorated(true);
        setContentPane(panel);
        setSize(470, 320);
        setLocationRelativeTo(owner);
    }

    public static void show(Component parent, List<String> events) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        DawnResolutionDialog dialog = new DawnResolutionDialog(owner, events);
        dialog.setVisible(true);
    }
}
