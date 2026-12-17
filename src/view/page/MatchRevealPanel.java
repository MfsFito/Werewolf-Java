package view.page;

import controller.ClientController;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import view.CircleAvatar;
import view.RoundedPanel;
import view.UiTheme;

/** Layar pengungkapan role sebelum malam pertama dimulai. */
class MatchRevealPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final ClientController controller;
    private final Image backgroundImage;
    private final RoundedPanel card;
    private final JPanel dividerLine;
    private final CircleAvatar emblemAvatar;
    private final JLabel roleNameLabel;
    private final JLabel factionBadgeLabel;
    private final JLabel instructionLabel;
    private final JLabel countdownLabel;

    private Color accentColor = UiTheme.GAME_SILVER;
    private Color accentDeep = UiTheme.GAME_CARD_NIGHT;

    MatchRevealPanel(ClientController controller) {
        this.controller = controller;
        this.backgroundImage = UiTheme.loadBackgroundImage("02-night-village-background.png");

        setLayout(new GridBagLayout());
        setOpaque(true);
        setBackground(UiTheme.GAME_BG_OBSIDIAN);

        card = new RoundedPanel(null, new Color(20, 17, 22, 240), UiTheme.withAlpha(accentColor, 160), 22, 1.5f);
        card.setPreferredSize(new Dimension(470, 520));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(36, 36, 32, 36));

        JLabel headerLabel = new JLabel("ROLEMU ADALAH", SwingConstants.CENTER);
        headerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        headerLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        headerLabel.setFont(UiTheme.displayFont(Font.BOLD, 24));

        dividerLine = new JPanel();
        dividerLine.setOpaque(true);
        dividerLine.setBackground(UiTheme.withAlpha(accentColor, 140));
        dividerLine.setAlignmentX(Component.CENTER_ALIGNMENT);
        Dimension lineSize = new Dimension(180, 2);
        dividerLine.setPreferredSize(lineSize);
        dividerLine.setMaximumSize(lineSize);

        emblemAvatar = new CircleAvatar(null, 164, accentColor, 2.5f);
        emblemAvatar.setAvatarSize(164, 12);
        emblemAvatar.setAlignmentX(Component.CENTER_ALIGNMENT);

        roleNameLabel = new JLabel("MENYIAPKAN PERAN", SwingConstants.CENTER);
        roleNameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        roleNameLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        roleNameLabel.setFont(UiTheme.displayFont(Font.BOLD, 23));

        factionBadgeLabel = new JLabel(" ", SwingConstants.CENTER);
        factionBadgeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        factionBadgeLabel.setOpaque(true);
        factionBadgeLabel.setFont(UiTheme.uiFont(Font.BOLD, 11));
        factionBadgeLabel.setVisible(false);

        instructionLabel = new JLabel("", SwingConstants.CENTER);
        instructionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        instructionLabel.setForeground(UiTheme.GAME_TEXT_FOG);
        instructionLabel.setFont(UiTheme.uiFont(Font.PLAIN, 13));

        countdownLabel = new JLabel("Dimulai dalam 8...", SwingConstants.CENTER);
        countdownLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        countdownLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        countdownLabel.setFont(UiTheme.displayFont(Font.BOLD, 18));

        card.add(headerLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(dividerLine);
        card.add(Box.createVerticalStrut(24));
        card.add(emblemAvatar);
        card.add(Box.createVerticalStrut(18));
        card.add(roleNameLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(factionBadgeLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(instructionLabel);
        card.add(Box.createVerticalGlue());
        card.add(countdownLabel);

        add(card);
        refreshRole();
    }

    void refreshRole() {
        String role = controller.getLocalRole();
        String faction = controller.getLocalFaction();
        String normalizedFaction = faction == null ? "" : faction.trim().toUpperCase(Locale.ROOT);

        if ("VILLAIN".equals(normalizedFaction)) {
            accentColor = UiTheme.GAME_CRIMSON_BRIGHT;
            accentDeep = UiTheme.GAME_CRIMSON_DEEP;
            factionBadgeLabel.setText("FAKSI VILLAIN");
            factionBadgeLabel.setVisible(true);
        } else if ("HERO".equals(normalizedFaction)) {
            accentColor = UiTheme.GAME_SAGE;
            accentDeep = UiTheme.GAME_SAGE_DEEP;
            factionBadgeLabel.setText("FAKSI HERO");
            factionBadgeLabel.setVisible(true);
        } else if (!normalizedFaction.isEmpty()) {
            accentColor = UiTheme.GAME_BRONZE_BRIGHT;
            accentDeep = UiTheme.GAME_BRONZE_DEEP;
            factionBadgeLabel.setText("FAKSI " + normalizedFaction);
            factionBadgeLabel.setVisible(true);
        } else {
            accentColor = UiTheme.GAME_SILVER;
            accentDeep = UiTheme.GAME_CARD_NIGHT;
            factionBadgeLabel.setVisible(false);
        }

        card.setBorderStyle(UiTheme.withAlpha(accentColor, 160), 1.5f);
        dividerLine.setBackground(UiTheme.withAlpha(accentColor, 140));
        emblemAvatar.setRing(accentColor, 2.5f);
        emblemAvatar.setGlowColor(accentColor);

        factionBadgeLabel.setBackground(accentDeep);
        factionBadgeLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        factionBadgeLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.withAlpha(accentColor, 160), 1),
            new EmptyBorder(4, 12, 4, 12)
        ));
        Dimension badgePref = factionBadgeLabel.getPreferredSize();
        factionBadgeLabel.setMaximumSize(badgePref);

        String instructionText;
        if (role == null || role.trim().isEmpty()) {
            roleNameLabel.setText("MENUNGGU PERAN");
            roleNameLabel.setForeground(UiTheme.GAME_TEXT_FOG);
            instructionText = "Menunggu pembagian peran dari Host...";
        } else {
            roleNameLabel.setText(controller.displayRoleName(role).toUpperCase(Locale.ROOT));
            roleNameLabel.setForeground("VILLAIN".equals(normalizedFaction) ? UiTheme.GAME_CRIMSON_BRIGHT : UiTheme.GAME_TEXT_BONE);
            instructionText = controller.getRoleDescription();
        }
        instructionLabel.setText(
            "<html><div style='width:310px;text-align:center;line-height:1.4'>"
                + UiTheme.escapeHtml(instructionText)
                + "</div></html>"
        );

        ImageIcon icon = UiTheme.loadRoleAvatar(role, 160);
        emblemAvatar.setImage(icon == null ? null : icon.getImage());
        revalidate();
        repaint();
    }

    void setCountdownSeconds(int seconds) {
        countdownLabel.setText("Dimulai dalam " + Math.max(1, seconds) + "...");
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        int w = getWidth();
        int h = getHeight();

        UiTheme.drawCoverImage(g, backgroundImage, w, h);
        g.setColor(new Color(10, 9, 12, 185));
        g.fillRect(0, 0, w, h);

        float radius = Math.max(1f, Math.max(w, h) * 0.65f);
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(w / 2f, h / 2f),
            radius,
            new float[]{0.0f, 0.52f, 1.0f},
            new Color[]{
                UiTheme.withAlpha(accentColor, 42),
                new Color(10, 9, 12, 70),
                new Color(4, 3, 6, 225)
            }
        ));
        g.fillRect(0, 0, w, h);
        g.dispose();
    }
}
