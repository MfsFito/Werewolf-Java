package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

/** Tombol Swing dengan sudut membulat serta efek hover dan pressed bawaan. */
public class RoundedButton extends JButton {
    private static final long serialVersionUID = 1L;

    private Color normalBg;
    private Color hoverBg;
    private Color pressedBg;
    private Color disabledBg = new Color(34, 30, 36, 190);
    private Color normalBorder;
    private Color hoverBorder;
    private Color disabledBorder = new Color(62, 55, 64);
    private Color enabledFg = UiTheme.GAME_TEXT_BONE;
    private int radius = 10;
    private boolean hovered;

    public RoundedButton(String text) {
        this(text, null);
    }

    public RoundedButton(String text, Icon icon) {
        super(text);
        if (icon != null) {
            setIcon(icon);
        }
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(enabledFg);
        setFont(UiTheme.uiFont(java.awt.Font.BOLD, 13));
        setBorder(new EmptyBorder(9, 16, 9, 16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        applySecondaryColors();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    public void setRadius(int radius) {
        this.radius = Math.max(0, radius);
        repaint();
    }

    public void setColors(Color normalBg, Color hoverBg, Color pressedBg, Color normalBorder, Color hoverBorder) {
        this.normalBg = normalBg;
        this.hoverBg = hoverBg;
        this.pressedBg = pressedBg;
        this.normalBorder = normalBorder;
        this.hoverBorder = hoverBorder;
        repaint();
    }

    public void setEnabledForeground(Color color) {
        this.enabledFg = color == null ? UiTheme.GAME_TEXT_BONE : color;
        setForeground(isEnabled() ? enabledFg : UiTheme.GAME_TEXT_DIM);
    }

    public void applyPrimaryColors() {
        setColors(
            UiTheme.GAME_CRIMSON,
            UiTheme.GAME_CRIMSON_BRIGHT,
            UiTheme.GAME_CRIMSON_DEEP,
            UiTheme.withAlpha(UiTheme.GAME_CRIMSON_BRIGHT, 190),
            UiTheme.GAME_TEXT_BONE
        );
    }

    public void applySecondaryColors() {
        setColors(
            UiTheme.GAME_CARD_NIGHT,
            UiTheme.GAME_CARD_HOVER,
            UiTheme.GAME_INPUT_BG,
            UiTheme.GAME_BORDER_ASH,
            UiTheme.GAME_BRONZE_BRIGHT
        );
    }

    public void applyBronzeColors() {
        setColors(
            UiTheme.GAME_BRONZE_DEEP,
            UiTheme.GAME_BRONZE,
            UiTheme.GAME_INPUT_BG,
            UiTheme.GAME_BRONZE_BRIGHT,
            UiTheme.GAME_TEXT_BONE
        );
    }

    @Override
    public void setIcon(Icon defaultIcon) {
        super.setIcon(defaultIcon);
        if (defaultIcon instanceof ImageIcon) {
            setDisabledIcon(UiTheme.createDimmedIcon((ImageIcon) defaultIcon, 0.36f));
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setForeground(enabled ? enabledFg : UiTheme.GAME_TEXT_DIM);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill;
        Color stroke;
        if (!isEnabled()) {
            fill = disabledBg;
            stroke = disabledBorder;
        } else if (getModel().isPressed()) {
            fill = pressedBg;
            stroke = hoverBorder;
        } else if (hovered) {
            fill = hoverBg;
            stroke = hoverBorder;
        } else {
            fill = normalBg;
            stroke = normalBorder;
        }

        int w = getWidth() - 1;
        int h = getHeight() - 1;
        g.setColor(fill);
        g.fillRoundRect(0, 0, w, h, radius, radius);
        if (stroke != null) {
            g.setColor(stroke);
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(0, 0, w, h, radius, radius);
        }
        g.dispose();
        super.paintComponent(graphics);
    }
}
