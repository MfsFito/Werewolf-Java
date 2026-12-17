package view.page;

import controller.ClientController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import view.RoundedButton;
import view.RoundedPanel;
import view.UiTheme;

/**
 * Panel Room Chat di sisi kanan layar In-Game.
 * Menyediakan tab Diskusi, Serigala, dan Arwah.
 * Pesan sistem/kronik digabung ke dalam tab Diskusi dengan warna font khusus agar mudah dibedakan.
 */
class GameChatPanel extends RoundedPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final Color SYS_TAG_DEFAULT = new Color(224, 186, 130);
    private static final Color SYS_BODY_DEFAULT = new Color(222, 204, 178);
    private static final Color SYS_TAG_VOTE = new Color(224, 162, 104);
    private static final Color SYS_BODY_VOTE = new Color(232, 205, 176);
    private static final Color SYS_TAG_DEATH = new Color(232, 118, 120);
    private static final Color SYS_BODY_DEATH = new Color(240, 192, 193);
    private static final Color SYS_TAG_WHISPER = new Color(196, 167, 242);
    private static final Color SYS_BODY_WHISPER = new Color(219, 206, 240);

    private final ClientController controller;

    private final CardLayout streamLayout = new CardLayout();
    private final JPanel streamContainer = new JPanel(streamLayout);
    private final JTextPane[] chatPanes = new JTextPane[3];
    private final JButton[] tabButtons = new JButton[3];

    private final JLabel titleLabel;
    private final JLabel channelHintLabel;
    private final JLabel lockIconLabel;
    private final PlaceholderTextField chatInput;
    private final RoundedButton sendButton;
    private final RoundedPanel streamWrapper;
    private final RoundedPanel composerBox;

    private ChatChannel selectedChannel = ChatChannel.PUBLIC;
    private Color surfaceColor = UiTheme.GAME_SURFACE_NIGHT;
    private Color borderColor = UiTheme.GAME_BORDER_ASH;
    private Color accentColor = UiTheme.GAME_CRIMSON_BRIGHT;
    private final Color inputBgColor = UiTheme.GAME_INPUT_BG;

    GameChatPanel(ClientController controller) {
        super(new BorderLayout(0, 10), UiTheme.GAME_SURFACE_NIGHT, UiTheme.GAME_BORDER_ASH, 16, 1.2f);
        this.controller = controller;
        setBorder(new EmptyBorder(14, 14, 14, 14));

        // Header
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        titleLabel = new JLabel("Room Chat");
        titleLabel.setForeground(UiTheme.GAME_TEXT_BONE);
        titleLabel.setFont(UiTheme.displayFont(Font.BOLD, 19));
        titleLabel.setIcon(UiTheme.loadIcon("chat_public.png", 20));
        titleLabel.setIconTextGap(8);
        titleRow.add(titleLabel, BorderLayout.WEST);

        channelHintLabel = new JLabel("Diskusi dan info sistem desa");
        channelHintLabel.setAlignmentX(LEFT_ALIGNMENT);
        channelHintLabel.setForeground(UiTheme.GAME_TEXT_FOG);
        channelHintLabel.setFont(UiTheme.uiFont(Font.PLAIN, 11));
        channelHintLabel.setBorder(new EmptyBorder(3, 0, 8, 0));
        channelHintLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        // Custom 3-tab bar: Diskusi, Serigala, Arwah
        JPanel tabBar = new JPanel(new GridLayout(1, 3, 6, 0));
        tabBar.setOpaque(false);
        tabBar.setAlignmentX(LEFT_ALIGNMENT);
        tabBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        tabButtons[0] = createTabButton(0, "Diskusi", UiTheme.loadIcon("chat_public.png", 15));
        tabButtons[1] = createTabButton(1, "Serigala", UiTheme.loadRoleAvatar("WEREWOLF", 15));
        tabButtons[2] = createTabButton(2, "Arwah", UiTheme.loadRoleAvatar("GHOST", 15));
        for (JButton btn : tabButtons) {
            tabBar.add(btn);
        }

        header.add(titleRow);
        header.add(channelHintLabel);
        header.add(tabBar);
        header.add(Box.createVerticalStrut(2));

        // Message streams
        streamContainer.setOpaque(false);
        for (int i = 0; i < chatPanes.length; i++) {
            JTextPane pane = new JTextPane();
            pane.setEditable(false);
            pane.setOpaque(false);
            pane.setForeground(UiTheme.GAME_TEXT_BONE);
            pane.setFont(UiTheme.uiFont(Font.PLAIN, 12));
            pane.setBorder(new EmptyBorder(8, 10, 8, 10));
            chatPanes[i] = pane;

            JScrollPane scroll = new JScrollPane(pane);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(14);
            UiTheme.applyThinScrollBar(scroll, new Color(92, 82, 94, 180), new Color(0, 0, 0, 0));
            streamContainer.add(scroll, "TAB_" + i);
        }

        streamWrapper = new RoundedPanel(new BorderLayout(), new Color(12, 10, 13, 182), UiTheme.withAlpha(borderColor, 120), 12, 1f);
        streamWrapper.add(streamContainer, BorderLayout.CENTER);

        // Composer row (Pesan + square send button)
        composerBox = new RoundedPanel(new BorderLayout(6, 0), inputBgColor, borderColor, 10, 1f);
        composerBox.setBorder(new EmptyBorder(4, 10, 4, 8));

        lockIconLabel = new JLabel(UiTheme.loadIcon("lock.png", 15));
        lockIconLabel.setVisible(false);

        chatInput = new PlaceholderTextField("Pesan");
        chatInput.setOpaque(false);
        chatInput.setForeground(UiTheme.GAME_TEXT_BONE);
        chatInput.setCaretColor(UiTheme.GAME_TEXT_BONE);
        chatInput.setFont(UiTheme.uiFont(Font.PLAIN, 13));
        chatInput.setBorder(new EmptyBorder(6, 2, 6, 2));
        chatInput.setSelectionColor(UiTheme.GAME_CRIMSON);
        chatInput.setSelectedTextColor(UiTheme.GAME_TEXT_BONE);

        composerBox.add(lockIconLabel, BorderLayout.WEST);
        composerBox.add(chatInput, BorderLayout.CENTER);

        sendButton = new RoundedButton("");
        sendButton.setRadius(10);
        sendButton.setBorder(new EmptyBorder(0, 0, 0, 0));
        sendButton.setColors(UiTheme.GAME_CRIMSON, accentColor, UiTheme.GAME_CRIMSON_DEEP, new Color(255, 255, 255, 45), new Color(255, 255, 255, 90));
        sendButton.setPreferredSize(new Dimension(42, 40));
        sendButton.setToolTipText("Kirim pesan");
        ImageIcon sendIcon = UiTheme.loadIcon("send.png", 18);
        if (sendIcon != null) {
            sendButton.setIcon(sendIcon);
        } else {
            sendButton.setText(">");
            sendButton.setFont(UiTheme.uiFont(Font.BOLD, 16));
        }

        JPanel composerRow = new JPanel(new BorderLayout(8, 0));
        composerRow.setOpaque(false);
        composerRow.add(composerBox, BorderLayout.CENTER);
        composerRow.add(sendButton, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(streamWrapper, BorderLayout.CENTER);
        add(composerRow, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> sendChat());
        chatInput.addActionListener(e -> sendChat());

        selectChannel(ChatChannel.PUBLIC);
        updatePermissions();
    }

    private JButton createTabButton(int index, String label, ImageIcon icon) {
        JButton button = new JButton(label) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = indexForChannel(selectedChannel) == index;
                if (active) {
                    g.setColor(UiTheme.withAlpha(accentColor, 44));
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g.setColor(accentColor);
                    g.setStroke(new BasicStroke(2f));
                    g.drawLine(8, getHeight() - 2, getWidth() - 8, getHeight() - 2);
                } else {
                    g.setColor(new Color(28, 24, 30, 140));
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setIcon(icon);
        button.setDisabledIcon(UiTheme.createDimmedIcon(icon, 0.34f));
        button.setIconTextGap(5);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setFont(UiTheme.uiFont(Font.BOLD, 11));
        button.setForeground(UiTheme.GAME_TEXT_FOG);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(7, 4, 7, 4));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> {
            if (button.isEnabled()) {
                selectChannel(channelForIndex(index));
            }
        });
        return button;
    }

    void applyPhaseTheme(GamePhase phase) {
        if (phase == GamePhase.DAWN) {
            surfaceColor = UiTheme.GAME_SURFACE_DAWN;
            borderColor = UiTheme.GAME_BORDER_DAY;
            accentColor = UiTheme.GAME_BRONZE_BRIGHT;
        } else if (phase == GamePhase.DAY_DISCUSSION || phase == GamePhase.DAY_VOTING) {
            surfaceColor = UiTheme.GAME_SURFACE_DAY;
            borderColor = UiTheme.GAME_BORDER_DAY;
            accentColor = phase == GamePhase.DAY_VOTING ? UiTheme.GAME_CRIMSON_BRIGHT : UiTheme.GAME_BRONZE_BRIGHT;
        } else {
            surfaceColor = UiTheme.GAME_SURFACE_NIGHT;
            borderColor = UiTheme.GAME_BORDER_ASH;
            accentColor = UiTheme.GAME_CRIMSON_BRIGHT;
        }
        setStyle(surfaceColor, borderColor, 1.2f);
        streamWrapper.setBorderColor(UiTheme.withAlpha(borderColor, 120));
        composerBox.setBorderColor(chatInput.isEnabled() ? borderColor : new Color(50, 45, 52));
        sendButton.setColors(UiTheme.GAME_CRIMSON, accentColor, UiTheme.GAME_CRIMSON_DEEP, new Color(255, 255, 255, 45), new Color(255, 255, 255, 90));
        updatePermissions();
        repaint();
    }

    void selectChannelForPhase(GamePhase phase) {
        if (!controller.isLocalAlive() && controller.canAccessGhostChat() && phase != GamePhase.FINISHED) {
            selectChannel(ChatChannel.GHOST);
            return;
        }
        if (phase == GamePhase.NIGHT && controller.canAccessWerewolfChat()) {
            selectChannel(ChatChannel.WEREWOLF);
        } else if (phase == GamePhase.DAWN || phase == GamePhase.DAY_DISCUSSION || phase == GamePhase.DAY_VOTING) {
            selectChannel(ChatChannel.PUBLIC);
        }
    }

    void selectChannel(ChatChannel channel) {
        if (channel == null || channel == ChatChannel.SYSTEM_LOG) {
            channel = ChatChannel.PUBLIC;
        }
        if (channel == ChatChannel.WEREWOLF && !controller.canAccessWerewolfChat()) {
            channel = ChatChannel.PUBLIC;
        }
        if (channel == ChatChannel.GHOST && !controller.canAccessGhostChat()) {
            channel = ChatChannel.PUBLIC;
        }
        selectedChannel = channel;
        int idx = indexForChannel(channel);
        streamLayout.show(streamContainer, "TAB_" + idx);
        updatePermissions();
    }

    void selectGhostTab() {
        if (controller.canAccessGhostChat()) {
            selectChannel(ChatChannel.GHOST);
        }
    }

    void updatePermissions() {
        boolean canWolf = controller.canAccessWerewolfChat();
        boolean canGhost = controller.canAccessGhostChat();
        tabButtons[1].setEnabled(canWolf);
        tabButtons[2].setEnabled(canGhost);

        if (selectedChannel == ChatChannel.WEREWOLF && !canWolf) {
            selectedChannel = ChatChannel.PUBLIC;
            streamLayout.show(streamContainer, "TAB_0");
        }
        if (selectedChannel == ChatChannel.GHOST && !canGhost) {
            selectedChannel = ChatChannel.PUBLIC;
            streamLayout.show(streamContainer, "TAB_0");
        }

        int activeIdx = indexForChannel(selectedChannel);
        for (int i = 0; i < tabButtons.length; i++) {
            JButton btn = tabButtons[i];
            if (!btn.isEnabled()) {
                btn.setForeground(UiTheme.GAME_TEXT_DIM);
            } else if (i == activeIdx) {
                btn.setForeground(UiTheme.GAME_TEXT_BONE);
            } else {
                btn.setForeground(UiTheme.GAME_TEXT_FOG);
            }
            btn.repaint();
        }

        boolean canWrite = controller.canWriteChat(selectedChannel);
        chatInput.setEnabled(canWrite);
        sendButton.setEnabled(canWrite);
        lockIconLabel.setVisible(!canWrite);
        chatInput.setPlaceholder(canWrite ? "Pesan" : "Kanal terkunci");
        channelHintLabel.setText(describeChannel(selectedChannel, canWrite));
        composerBox.setBorderColor(chatInput.isEnabled() ? borderColor : new Color(50, 45, 52));
        composerBox.repaint();
        sendButton.repaint();
    }

    private String describeChannel(ChatChannel channel, boolean canWrite) {
        switch (channel) {
            case WEREWOLF:
                return canWrite ? "Bisikan rahasia sesama Serigala" : "Kanal Serigala hanya aktif saat malam";
            case GHOST:
                return canWrite ? "Hanya terdengar oleh warga yang gugur" : "Kanal Arwah tidak aktif";
            default:
                if (canWrite) {
                    return "Terbuka untuk seluruh warga hidup";
                }
                if (!controller.isLocalAlive()) {
                    return "Pemain gugur hanya dapat membaca";
                }
                return "Diskusi ditutup sementara (info sistem tetap tampil)";
        }
    }

    void appendMessage(ChatChannel channel, String sender, String content) {
        if (channel == null || content == null || content.trim().isEmpty()) {
            return;
        }
        boolean isSystem = channel == ChatChannel.SYSTEM_LOG;
        int index = isSystem ? 0 : indexForChannel(channel);
        if (index < 0 || index >= chatPanes.length || chatPanes[index] == null) {
            return;
        }

        String safeSender = (sender == null || sender.trim().isEmpty()) ? "SISTEM" : sender.trim();
        String safeContent = content.trim();
        String time = LocalTime.now().format(TIME_FMT);

        StyledDocument doc = chatPanes[index].getStyledDocument();
        SimpleAttributeSet timeStyle = new SimpleAttributeSet();
        StyleConstants.setForeground(timeStyle, UiTheme.GAME_TEXT_DIM);
        StyleConstants.setFontSize(timeStyle, 10);

        SimpleAttributeSet senderStyle = new SimpleAttributeSet();
        StyleConstants.setBold(senderStyle, true);
        StyleConstants.setFontSize(senderStyle, 12);

        SimpleAttributeSet bodyStyle = new SimpleAttributeSet();
        StyleConstants.setFontSize(bodyStyle, 12);

        try {
            if (doc.getLength() > 0) {
                doc.insertString(doc.getLength(), "\n", bodyStyle);
            }
            doc.insertString(doc.getLength(), "[" + time + "] ", timeStyle);

            if (isSystem) {
                String lower = safeContent.toLowerCase(Locale.ROOT);
                String tag;
                Color tagColor;
                Color bodyColor;
                if ("BISIKAN".equalsIgnoreCase(safeSender)) {
                    tag = "[BISIKAN] ";
                    tagColor = SYS_TAG_WHISPER;
                    bodyColor = SYS_BODY_WHISPER;
                } else if (lower.contains("gugur") || lower.contains("dieliminasi") || lower.contains("tereliminasi")) {
                    tag = "[SISTEM] ";
                    tagColor = SYS_TAG_DEATH;
                    bodyColor = SYS_BODY_DEATH;
                } else if ("VOTE".equalsIgnoreCase(safeSender) || lower.contains("memilih ") || lower.contains("mengunci suara")) {
                    tag = "[VOTE] ";
                    tagColor = SYS_TAG_VOTE;
                    bodyColor = SYS_BODY_VOTE;
                } else {
                    tag = "[SISTEM] ";
                    tagColor = SYS_TAG_DEFAULT;
                    bodyColor = SYS_BODY_DEFAULT;
                }
                StyleConstants.setForeground(senderStyle, tagColor);
                StyleConstants.setFontSize(senderStyle, 11);
                StyleConstants.setForeground(bodyStyle, bodyColor);
                StyleConstants.setItalic(bodyStyle, true);
                doc.insertString(doc.getLength(), tag, senderStyle);
                doc.insertString(doc.getLength(), safeContent + "\n", bodyStyle);
            } else {
                StyleConstants.setForeground(senderStyle, senderColorFor(channel));
                StyleConstants.setForeground(bodyStyle, UiTheme.GAME_TEXT_BONE);
                doc.insertString(doc.getLength(), safeSender + ": ", senderStyle);
                doc.insertString(doc.getLength(), safeContent + "\n", bodyStyle);
            }
            chatPanes[index].setCaretPosition(doc.getLength());
        } catch (BadLocationException ignored) {
        }
    }

    private Color senderColorFor(ChatChannel channel) {
        if (channel == ChatChannel.WEREWOLF) {
            return UiTheme.GAME_CRIMSON_BRIGHT;
        }
        if (channel == ChatChannel.GHOST) {
            return UiTheme.GAME_GHOST;
        }
        return UiTheme.GAME_TEXT_BONE;
    }

    void clearAll() {
        for (JTextPane pane : chatPanes) {
            if (pane != null) {
                pane.setText("");
            }
        }
        selectChannel(ChatChannel.PUBLIC);
    }

    private void sendChat() {
        String text = chatInput.getText().trim();
        if (text.isEmpty() || !controller.canWriteChat(selectedChannel)) {
            return;
        }
        controller.sendChat(selectedChannel, text);
        chatInput.setText("");
    }

    private static ChatChannel channelForIndex(int index) {
        switch (index) {
            case 1: return ChatChannel.WEREWOLF;
            case 2: return ChatChannel.GHOST;
            default: return ChatChannel.PUBLIC;
        }
    }

    private static int indexForChannel(ChatChannel channel) {
        if (channel == null) {
            return 0;
        }
        switch (channel) {
            case WEREWOLF: return 1;
            case GHOST: return 2;
            default: return 0;
        }
    }

    private static final class PlaceholderTextField extends JTextField {
        private static final long serialVersionUID = 1L;
        private String placeholder;

        private PlaceholderTextField(String placeholder) {
            this.placeholder = placeholder;
        }

        private void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if ((getText() == null || getText().isEmpty()) && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(UiTheme.GAME_TEXT_DIM);
                g.setFont(getFont());
                int baseline = (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent();
                g.drawString(placeholder, getInsets().left, baseline);
                g.dispose();
            }
        }
    }
}
