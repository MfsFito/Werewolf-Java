package view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import javax.swing.JComponent;

/** Komponen avatar berbentuk lingkaran dengan cincin tepi dan glow opsional. */
public class CircleAvatar extends JComponent {
    private static final long serialVersionUID = 1L;

    private Image image;
    private Color ringColor = UiTheme.GAME_BORDER_ASH;
    private float ringWidth = 1.5f;
    private float imageAlpha = 1.0f;
    private Color glowColor;
    private int glowPadding;

    public CircleAvatar(Image image, int size, Color ringColor, float ringWidth) {
        this.image = image;
        this.ringColor = ringColor;
        this.ringWidth = ringWidth;
        setOpaque(false);
        setAvatarSize(size, 0);
    }

    public void setAvatarSize(int avatarSize, int glowPadding) {
        this.glowPadding = Math.max(0, glowPadding);
        int total = Math.max(16, avatarSize) + this.glowPadding * 2;
        Dimension dim = new Dimension(total, total);
        setPreferredSize(dim);
        setMinimumSize(dim);
        setMaximumSize(dim);
        revalidate();
        repaint();
    }

    public void setImage(Image image) {
        this.image = image;
        repaint();
    }

    public void setRing(Color ringColor, float ringWidth) {
        this.ringColor = ringColor;
        this.ringWidth = ringWidth;
        repaint();
    }

    public void setImageAlpha(float alpha) {
        this.imageAlpha = Math.max(0.05f, Math.min(1.0f, alpha));
        repaint();
    }

    public void setGlowColor(Color glowColor) {
        this.glowColor = glowColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int size = Math.min(getWidth(), getHeight());
        int ox = (getWidth() - size) / 2;
        int oy = (getHeight() - size) / 2;

        if (glowColor != null && glowPadding > 0) {
            float radius = Math.max(1f, size / 2f);
            g.setPaint(new RadialGradientPaint(
                new Point2D.Float(ox + radius, oy + radius),
                radius,
                new float[]{0.45f, 1.0f},
                new Color[]{UiTheme.withAlpha(glowColor, 95), UiTheme.withAlpha(glowColor, 0)}
            ));
            g.fillOval(ox, oy, size, size);
        }

        int pad = glowPadding + 1;
        int inner = Math.max(8, size - pad * 2);
        int ix = ox + pad;
        int iy = oy + pad;

        g.setColor(new Color(14, 12, 16));
        g.fillOval(ix, iy, inner, inner);

        if (image != null) {
            Graphics2D clipped = (Graphics2D) g.create();
            clipped.setClip(new Ellipse2D.Float(ix + 1, iy + 1, inner - 2, inner - 2));
            clipped.setComposite(AlphaComposite.SrcOver.derive(imageAlpha));
            clipped.drawImage(image, ix + 1, iy + 1, inner - 2, inner - 2, null);
            clipped.dispose();
        }

        if (ringColor != null && ringWidth > 0f) {
            g.setColor(ringColor);
            g.setStroke(new BasicStroke(ringWidth));
            g.drawOval(ix, iy, inner, inner);
        }

        g.dispose();
    }
}
