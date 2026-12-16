package view.page;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.UiTheme;

public final class ModePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JTextField serverIpField = new JTextField();
    private final JTextField portField = new JTextField("5000");
    private final JLabel serverIpLabel = new JLabel();
    private final JLabel statusLabel = new JLabel("Pilih cara bermain untuk melanjutkan.");
    private final JButton onlineButton = new JButton("Pilih Play Online");
    private final JButton lanButton = new JButton("Pilih LAN");
    private final JButton hostButton = new JButton("Jalankan Server Host");
    private final JPanel connectionPanel = new JPanel(new GridLayout(2, 2, 10, 8));
    private JPanel onlineCard;
    private JPanel lanCard;

    private String savedOnlineIp = "";
    private String savedLanIp = "127.0.0.1";
    private boolean onlineMode;
    private boolean lastAppliedOnlineMode = true;
    private boolean busy;
    private Runnable onSelectMode;
    private Runnable onHostMode;

    public ModePanel() {
        super(new BorderLayout());
        setOpaque(false);
        JPanel backdrop = UiTheme.createAuthBackdrop();
        backdrop.add(buildContent());
        add(backdrop, BorderLayout.CENTER);
        applyMode();
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(20, 32, 24, 32));

        JPanel brand = new JPanel(new BorderLayout(0, 5));
        brand.setOpaque(false);
        JLabel title = UiTheme.authHeading("Werewolf: Hollow Night", 30);
        JLabel tagline = UiTheme.authBody("Pilih gerbang menuju desa yang diselimuti kabut malam.");
        brand.add(title, BorderLayout.CENTER);
        brand.add(tagline, BorderLayout.SOUTH);
        content.add(brand, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(buildModeCards(), BorderLayout.CENTER);
        center.add(buildConnectionPanel(), BorderLayout.SOUTH);
        content.add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 9));
        footer.setOpaque(false);
        statusLabel.setForeground(UiTheme.AUTH_MUTED);
        statusLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
        footer.add(statusLabel, BorderLayout.NORTH);
        JLabel note = UiTheme.authBody("Mode LAN: satu pemain menjalankan Host. Mode Online: gunakan server yang disediakan.");
        footer.add(note, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        return content;
    }

    private JPanel buildModeCards() {
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));
        cards.setOpaque(false);
        onlineCard = buildModeCard(
                "Play Online",
                "Terhubung ke server permainan online. Alamat server dapat ditemukan otomatis, atau isi IP secara manual.",
                onlineButton,
                true);
        lanCard = buildModeCard(
                "LAN / Hotspot",
                "Bermain bersama teman dalam satu jaringan. Sambungkan ke Host atau jalankan server Host dari perangkat ini.",
                lanButton,
                false);
        cards.add(onlineCard);
        cards.add(lanCard);
        onlineButton.addActionListener(event -> chooseMode(true));
        lanButton.addActionListener(event -> chooseMode(false));
        makeCardSelectable(onlineCard, onlineButton, true);
        makeCardSelectable(lanCard, lanButton, false);
        return cards;
    }

    private JPanel buildModeCard(String title, String description, JButton button, boolean featured) {
        JPanel card = UiTheme.authCard();
        card.setLayout(new BorderLayout(0, 13));
        card.setBorder(BorderFactory.createCompoundBorder(new LineBorder(UiTheme.AUTH_BORDER, 1, true),
                new EmptyBorder(19, 20, 19, 20)));

        JLabel icon = new JLabel(featured ? "✦" : "⌂", SwingConstants.CENTER);
        icon.setForeground(featured ? new Color(173, 160, 255) : new Color(133, 171, 235));
        icon.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 28));
        icon.setPreferredSize(new Dimension(48, 44));
        card.add(icon, BorderLayout.WEST);

        JPanel copy = new JPanel(new BorderLayout(0, 9));
        copy.setOpaque(false);
        JLabel heading = UiTheme.authHeading(title, 19);
        JLabel text = new JLabel("<html><div style='width:220px'>" + description + "</div></html>");
        text.setForeground(UiTheme.AUTH_MUTED);
        text.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
        copy.add(heading, BorderLayout.NORTH);
        copy.add(text, BorderLayout.CENTER);
        card.add(copy, BorderLayout.CENTER);

        UiTheme.styleAuthButton(button, true);
        card.add(button, BorderLayout.SOUTH);
        return card;
    }

    private void makeCardSelectable(JPanel card, JButton button, boolean online) {
        MouseAdapter selector = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1 && button.isEnabled()) {
                    selectMode(online);
                }
            }

            @Override
            public void mouseEntered(MouseEvent event) {
                card.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            }
        };
        addSelectorToCard(card, button, selector);
    }

    private void addSelectorToCard(java.awt.Component component, JButton modeButton, MouseAdapter selector) {
        if (component != modeButton) {
            component.addMouseListener(selector);
            component.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }
        if (component instanceof java.awt.Container) {
            for (java.awt.Component child : ((java.awt.Container) component).getComponents()) {
                addSelectorToCard(child, modeButton, selector);
            }
        }
    }

    private JPanel buildConnectionPanel() {
        JPanel panel = UiTheme.authCard();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(UiTheme.AUTH_BORDER, 1, true),
                new EmptyBorder(14, 16, 14, 16)));

        serverIpLabel.setForeground(UiTheme.AUTH_TEXT);
        serverIpLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        JLabel portLabel = new JLabel("Port TCP");
        portLabel.setForeground(UiTheme.AUTH_TEXT);
        portLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        UiTheme.styleAuthInput(serverIpField);
        UiTheme.styleAuthInput(portField);

        connectionPanel.setOpaque(false);
        connectionPanel.add(serverIpLabel);
        connectionPanel.add(portLabel);
        connectionPanel.add(serverIpField);
        connectionPanel.add(portField);
        panel.add(connectionPanel, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        UiTheme.styleAuthButton(hostButton, false);
        int actionHeight = hostButton.getPreferredSize().height;
        actions.setPreferredSize(new Dimension(1, actionHeight));
        actions.setMinimumSize(new Dimension(1, actionHeight));
        hostButton.addActionListener(event -> runCallback(onHostMode));
        actions.add(hostButton);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void chooseMode(boolean online) {
        selectMode(online);
        runCallback(onSelectMode);
    }

    private void selectMode(boolean online) {
        saveCurrentAddress();
        onlineMode = online;
        applyMode();
        statusLabel.setText(online
                ? "Play Online dipilih. IP boleh dikosongkan untuk pencarian alamat server."
                : "LAN dipilih. Jalankan server Host atau gunakan IP Host teman.");
        updateModeHighlight();
    }

    private void applyMode() {
        if (lastAppliedOnlineMode != onlineMode) {
            serverIpField.setText(onlineMode ? savedOnlineIp : savedLanIp);
            lastAppliedOnlineMode = onlineMode;
        }
        serverIpLabel.setText(onlineMode ? "IP / Domain Server (opsional)" : "IP Host LAN");
        hostButton.setVisible(!onlineMode);
        hostButton.setEnabled(!busy && !onlineMode);
        updateModeHighlight();
        revalidate();
        repaint();
    }

    private void updateModeHighlight() {
        setCardHighlight(onlineCard, onlineMode);
        setCardHighlight(lanCard, !onlineMode);
    }

    private static void setCardHighlight(JPanel card, boolean selected) {
        if (card == null) {
            return;
        }
        Color borderColor = selected ? new Color(100, 145, 255) : UiTheme.AUTH_BORDER;
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(borderColor, 1, true),
                new EmptyBorder(19, 20, 19, 20)));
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
                throw new NumberFormatException("Port is outside the valid range.");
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
        statusLabel.setText(message == null || message.trim().isEmpty() ? " " : message);
        statusLabel.setForeground(message != null && message.toLowerCase().contains("gagal")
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
