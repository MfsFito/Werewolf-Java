package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Panel Swing standar dengan sudut membulat dan border yang bisa diubah warnanya. */
public class RoundedPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private Color fillColor;
    private Color borderColor;
    private int radius;
    private float borderWidth;

    public RoundedPanel(LayoutManager layout, Color fillColor, Color borderColor, int radius) {
        this(layout, fillColor, borderColor, radius, 1f);
    }

    public RoundedPanel(LayoutManager layout, Color fillColor, Color borderColor, int radius, float borderWidth) {
        super(layout);
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.radius = Math.max(0, radius);
        this.borderWidth = Math.max(0f, borderWidth);
        setOpaque(false);
    }

    public RoundedPanel(Color fillColor, Color borderColor, int radius) {
        this(null, fillColor, borderColor, radius, 1f);
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setBorderStyle(Color borderColor, float borderWidth) {
        this.borderColor = borderColor;
        this.borderWidth = Math.max(0f, borderWidth);
        repaint();
    }

    public void setStyle(Color fillColor, Color borderColor, float borderWidth) {
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.borderWidth = Math.max(0f, borderWidth);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        if (fillColor != null) {
            g.setColor(fillColor);
            g.fillRoundRect(0, 0, w, h, radius, radius);
        }
        if (borderColor != null && borderWidth > 0f) {
            g.setColor(borderColor);
            g.setStroke(new BasicStroke(borderWidth));
            g.drawRoundRect(0, 0, w, h, radius, radius);
        }
        g.dispose();
        super.paintComponent(graphics);
    }
}
