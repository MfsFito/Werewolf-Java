package view.page;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import view.RoundedButton;
import view.RoundedPanel;
import view.UiTheme;

public final class ModePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int CONTENT_WIDTH = 660;

    private final JTextField serverIpField = new JTextField();
    private final JTextField portField = new JTextField("5000");
    private final JLabel serverIpLabel = new JLabel("IP Host LAN");
    private final JLabel statusLabel = new JLabel("Pilih cara bermain untuk melanjutkan.", SwingConstants.CENTER);
    private final RoundedButton onlineButton = new RoundedButton("Pilih Play Online");
    private final RoundedButton lanButton = new RoundedButton("Pilih LAN");
    private final RoundedButton hostButton = new RoundedButton("Jalankan Server Host");
    private final RoundedPanel connectionWrapper;
    private RoundedPanel onlineCard;
    private RoundedPanel lanCard;

    private String savedOnlineIp = "";
    private String savedLanIp = "127.0.0.1";
    private boolean onlineMode = true;
    private boolean lastAppliedOnlineMode = false;
    private boolean busy;
    private Runnable onSelectMode;
    private Runnable onHostMode;

    public ModePanel() {
        super(new BorderLayout());
        setOpaque(false);
        this.connectionWrapper = buildConnectionPanel();

        JPanel centered = new JPanel(new GridBagLayout());
        centered.setOpaque(false);
        centered.setBorder(new EmptyBorder(24, 24, 24, 24));
        centered.add(buildContent());

        JPanel backdrop = UiTheme.createAuthBackdrop();
        backdrop.add(centered, BorderLayout.CENTER);
        add(backdrop, BorderLayout.CENTER);

        applyMode();
    }

    private JPanel buildContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setMaximumSize(new Dimension(CONTENT_WIDTH, Integer.MAX_VALUE));

        ImageIcon titleIcon = UiTheme.loadTitleLogo(78);
        JLabel title = titleIcon != null
            ? new JLabel(titleIcon, SwingConstants.CENTER)
            : UiTheme.authHeading("Werewolf: Hollow Night", 32);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = UiTheme.authBody("Pilih gerbang menuju desa yang diselimuti kabut malam.");
        tagline.setHorizontalAlignment(SwingConstants.CENTER);
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel cards = buildModeCards();
        cards.setAlignmentX(Component.CENTER_ALIGNMENT);

        connectionWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);

        statusLabel.setForeground(UiTheme.AUTH_MUTED);
        statusLabel.setFont(UiTheme.uiFont(Font.PLAIN, 12));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel note = UiTheme.authBody("Play Online otomatis mencari server. LAN membutuhkan IP Host teman.");
        note.setHorizontalAlignment(SwingConstants.CENTER);
        note.setFont(UiTheme.uiFont(Font.PLAIN, 11));
        note.setForeground(UiTheme.GAME_TEXT_DIM);
        note.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(tagline);
        content.add(Box.createVerticalStrut(26));
        content.add(cards);
        content.add(Box.createVerticalStrut(14));
        content.add(connectionWrapper);
        content.add(Box.createVerticalStrut(16));
        content.add(statusLabel);
        content.add(Box.createVerticalStrut(4));
        content.add(note);
        return content;
    }

    private JPanel buildModeCards() {
        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        Dimension cardsSize = new Dimension(CONTENT_WIDTH, 224);
        cards.setPreferredSize(cardsSize);
        cards.setMaximumSize(cardsSize);

        onlineCard = buildModeCard(
            "Play Online",
            "Terhubung otomatis ke server permainan online tanpa perlu mengisi IP atau port.",
            onlineButton,
            "phase_night.png"
        );
        lanCard = buildModeCard(
            "LAN / Hotspot",
            "Main bersama teman di satu jaringan Wi-Fi atau hotspot. Sambungkan ke Host atau jadi Host.",
            lanButton,
            "players.png"
        );
        cards.add(onlineCard);
        cards.add(lanCard);

        onlineButton.addActionListener(event -> chooseOnline());
        lanButton.addActionListener(event -> chooseLan());
        makeCardSelectable(onlineCard, onlineButton, true);
        makeCardSelectable(lanCard, lanButton, false);
        return cards;
    }

    private RoundedPanel buildModeCard(String title, String description, RoundedButton button, String iconFile) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), UiTheme.GAME_SURFACE_NIGHT, UiTheme.GAME_BORDER_ASH, 16, 1.2f);
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        ImageIcon icon = UiTheme.loadIcon(iconFile, 34);
        if (icon != null) {
            JLabel iconLabel = new JLabel(icon, SwingConstants.CENTER);
            iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            top.add(iconLabel);
            top.add(Box.createVerticalStrut(8));
        }

        JLabel heading = UiTheme.authHeading(title, 18);
        heading.setHorizontalAlignment(SwingConstants.CENTER);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        top.add(heading);

        JLabel text = new JLabel(
            "<html><div style='width:195px;text-align:center;line-height:1.4'>" + description + "</div></html>",
            SwingConstants.CENTER
        );
        text.setForeground(UiTheme.AUTH_MUTED);
        text.setFont(UiTheme.uiFont(Font.PLAIN, 12));

        UiTheme.styleAuthButton(button, true);
        button.setPreferredSize(new Dimension(100, 38));

        card.add(top, BorderLayout.NORTH);
        card.add(text, BorderLayout.CENTER);
        card.add(button, BorderLayout.SOUTH);
        return card;
    }

    private RoundedPanel buildConnectionPanel() {
        RoundedPanel panel = new RoundedPanel(new BorderLayout(10, 12), UiTheme.GAME_SURFACE_NIGHT, UiTheme.GAME_BORDER_ASH, 14, 1.2f);
        panel.setBorder(new EmptyBorder(14, 18, 14, 18));

        serverIpLabel.setForeground(UiTheme.AUTH_TEXT);
        serverIpLabel.setFont(UiTheme.uiFont(Font.BOLD, 12));
        JLabel portLabel = new JLabel("Port TCP");
        portLabel.setForeground(UiTheme.AUTH_TEXT);
        portLabel.setFont(UiTheme.uiFont(Font.BOLD, 12));
        UiTheme.styleAuthInput(serverIpField);
        UiTheme.styleAuthInput(portField);

        JPanel fields = new JPanel(new GridLayout(1, 2, 12, 0));
        fields.setOpaque(false);
        fields.add(buildLabeledField(serverIpLabel, serverIpField));
        fields.add(buildLabeledField(portLabel, portField));

        UiTheme.styleAuthButton(hostButton, false);
        hostButton.addActionListener(event -> runCallback(onHostMode));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(hostButton);

        panel.add(fields, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);

        int preferredHeight = panel.getPreferredSize().height;
        Dimension size = new Dimension(CONTENT_WIDTH, preferredHeight);
        panel.setPreferredSize(size);
        panel.setMaximumSize(size);
        return panel;
    }

    private static JPanel buildLabeledField(JLabel label, JTextField field) {
        JPanel group = new JPanel(new BorderLayout(0, 6));
        group.setOpaque(false);
        group.add(label, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        return group;
    }

    private void makeCardSelectable(JPanel card, JButton button, boolean online) {
        MouseAdapter selector = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1 && button.isEnabled()) {
                    selectMode(online);
                }
            }
        };
        attachClickListener(card, button, selector);
    }

    private void attachClickListener(Component component, JButton ignored, MouseAdapter listener) {
        if (component == ignored) {
            return;
        }
        component.addMouseListener(listener);
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (!(component instanceof Container)) {
            return;
        }
        for (Component child : ((Container) component).getComponents()) {
            attachClickListener(child, ignored, listener);
        }
    }

    private void chooseOnline() {
        selectMode(true);
        runCallback(onSelectMode);
    }

    private void chooseLan() {
        if (onlineMode) {
            selectMode(false);
            serverIpField.requestFocusInWindow();
            serverIpField.selectAll();
            return;
        }
        runCallback(onSelectMode);
    }

    private void selectMode(boolean online) {
        saveCurrentAddress();
        onlineMode = online;
        applyMode();
        statusLabel.setForeground(UiTheme.AUTH_MUTED);
        statusLabel.setText(online
            ? "Play Online dipilih. Alamat server akan ditemukan otomatis."
            : "Mode LAN aktif. Isi IP Host teman atau klik Jalankan Server Host.");
    }

    private void applyMode() {
        if (lastAppliedOnlineMode != onlineMode) {
            serverIpField.setText(onlineMode ? savedOnlineIp : savedLanIp);
            lastAppliedOnlineMode = onlineMode;
        }
        connectionWrapper.setVisible(!onlineMode);
        lanButton.setText(onlineMode ? "Pilih LAN" : "Masuk LAN");
        hostButton.setEnabled(!busy && !onlineMode);
        updateCardHighlight(onlineCard, onlineMode);
        updateCardHighlight(lanCard, !onlineMode);
        revalidate();
        repaint();
    }

    private static void updateCardHighlight(RoundedPanel card, boolean selected) {
        if (card == null) {
            return;
        }
        Color border = selected ? UiTheme.GAME_BRONZE_BRIGHT : UiTheme.GAME_BORDER_ASH;
        card.setBorderStyle(border, selected ? 1.8f : 1.2f);
    }

    private void saveCurrentAddress() {
        if (onlineMode) {
            savedOnlineIp = serverIpField.getText().trim();
        } else {
            savedLanIp = serverIpField.getText().trim();
        }
    }

    private static void runCallback(Runnable callback) {
        if (callback != null) {
            callback.run();
        }
    }

    public boolean isOnlineMode() {
        return onlineMode;
    }

    public boolean isLanMode() {
        return !onlineMode;
    }

    public String getServerIp() {
        return serverIpField.getText().trim();
    }

    public int getPort() {
        try {
            int port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("Port di luar rentang valid.");
            }
            return port;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port harus berupa angka antara 1 dan 65535.", e);
        }
    }

    public void setHostTarget(String ip, int port) {
        saveCurrentAddress();
        onlineMode = false;
        savedLanIp = ip == null ? "127.0.0.1" : ip;
        serverIpField.setText(savedLanIp);
        lastAppliedOnlineMode = false;
        portField.setText(String.valueOf(port));
        applyMode();
    }

    public void setServerTarget(String ip, int port) {
        String address = ip == null ? "" : ip;
        if (onlineMode) {
            savedOnlineIp = address;
        } else {
            savedLanIp = address;
        }
        serverIpField.setText(address);
        portField.setText(String.valueOf(port));
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        serverIpField.setEnabled(!busy);
        portField.setEnabled(!busy);
        onlineButton.setEnabled(!busy);
        lanButton.setEnabled(!busy);
        hostButton.setEnabled(!busy && !onlineMode);
    }

    public void showMessage(String message) {
        String text = message == null || message.trim().isEmpty() ? " " : message.trim();
        statusLabel.setText(text);
        statusLabel.setForeground(text.toLowerCase(Locale.ROOT).contains("gagal")
            ? UiTheme.AUTH_ERROR
            : UiTheme.AUTH_MUTED);
    }

    public void setOnSelectMode(Runnable onSelectMode) {
        this.onSelectMode = onSelectMode;
    }

    public void setOnHostMode(Runnable onHostMode) {
        this.onHostMode = onHostMode;
    }
}
