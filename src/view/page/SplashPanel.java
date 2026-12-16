package view.page;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import view.UiTheme;

public final class SplashPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final Image logoImage;
    private final JProgressBar progressBar = new JProgressBar(0, 100);

    public SplashPanel() {
        super(new BorderLayout(0, 12));
        setBackground(Color.BLACK);

        ImageIcon logo = UiTheme.loadProjectImageIcon("Werewolf Hollow Night Logo.png");
        if (logo == null || logo.getIconWidth() <= 0 || logo.getIconHeight() <= 0) {
            System.err.println("Logo splash tidak dapat dibaca: resources/Werewolf Hollow Night Logo.png");
            logoImage = null;
            JLabel fallbackTitle = UiTheme.authHeading("Werewolf: Hollow Night", 34);
            fallbackTitle.setHorizontalAlignment(SwingConstants.CENTER);
            add(fallbackTitle, BorderLayout.CENTER);
        } else {
            logoImage = logo.getImage();
        }

        progressBar.setStringPainted(false);
        progressBar.setForeground(UiTheme.AUTH_ACCENT);
        progressBar.setBackground(new Color(28, 38, 62));
        progressBar.setBorderPainted(false);
        progressBar.setValue(0);

        JLabel loadingLabel = UiTheme.authBody("Memuat permainan...");
        loadingLabel.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel loading = new JPanel(new BorderLayout(0, 8));
        loading.setOpaque(false);
        loading.add(loadingLabel, BorderLayout.NORTH);
        loading.add(progressBar, BorderLayout.CENTER);
        loading.setBorder(new EmptyBorder(0, 80, 35, 80));
        add(loading, BorderLayout.SOUTH);
    }

    public void setProgress(int progress) {
        progressBar.setValue(Math.max(0, Math.min(100, progress)));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (logoImage == null || logoImage.getWidth(this) <= 0 || logoImage.getHeight(this) <= 0) {
            return;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double scale = Math.max(
                (double) getWidth() / logoImage.getWidth(this),
                (double) getHeight() / logoImage.getHeight(this));
        int width = (int) Math.ceil(logoImage.getWidth(this) * scale);
        int height = (int) Math.ceil(logoImage.getHeight(this) * scale);
        g.drawImage(logoImage, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, this);
        g.dispose();
    }
}
