package view.page;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import view.UiTheme;

public final class MainMenuPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JLabel welcomeLabel = new JLabel("Selamat datang", SwingConstants.CENTER);
    private final JLabel usernameLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel statusLabel = new JLabel("Siap bermain", SwingConstants.CENTER);
    private final JTextField roomCodeField = new JTextField();
    private final JButton createRoomButton = new JButton("Buat Room");
    private final JButton joinRoomButton = new JButton("Gabung Room");
    private final JButton logoutButton = new JButton("Keluar Akun");
    private final Icon fallbackProfileIcon = new ProfileAvatarIcon();
    private final JButton profileButton = new JButton(fallbackProfileIcon);
    private Runnable onCreateRoom;
    private Runnable onJoinRoom;
    private Runnable onLogout;
    private Runnable onProfile;

    public MainMenuPanel() {
        super(new BorderLayout());
        setOpaque(false);

        JPanel backdrop = UiTheme.createMainMenuBackdrop();
        backdrop.setBorder(new EmptyBorder(28, 30, 28, 30));
        JPanel content = buildContent();
        backdrop.add(content, BorderLayout.CENTER);
        add(backdrop, BorderLayout.CENTER);

        createRoomButton.addActionListener(event -> runCallback(onCreateRoom));
        joinRoomButton.addActionListener(event -> runCallback(onJoinRoom));
        roomCodeField.addActionListener(event -> runCallback(onJoinRoom));
        logoutButton.addActionListener(event -> runCallback(onLogout));
        profileButton.addActionListener(event -> runCallback(onProfile));
        updateAccount(null);
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel brand = UiTheme.authHeading("WEREWOLF", 20);
        brand.setForeground(UiTheme.AUTH_TEXT);
        topBar.add(brand, BorderLayout.WEST);
        JPanel accountActions = new JPanel(new BorderLayout(10, 0));
        accountActions.setOpaque(false);
        profileButton.setToolTipText("Profile");
        profileButton.getAccessibleContext().setAccessibleName("Profile");
        profileButton.setPreferredSize(new Dimension(48, 48));
        profileButton.setBorderPainted(false);
        profileButton.setContentAreaFilled(false);
        profileButton.setFocusPainted(false);
        profileButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        accountActions.add(profileButton, BorderLayout.WEST);
        UiTheme.styleAuthButton(logoutButton, false);
        accountActions.add(logoutButton, BorderLayout.EAST);
        topBar.add(accountActions, BorderLayout.EAST);

        c.gridy = 0;
        c.insets = new Insets(0, 0, 34, 0);
        content.add(topBar, c);

        JPanel welcome = UiTheme.authCard();
        welcome.setLayout(new BorderLayout(0, 9));
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 30));
        welcomeLabel.setForeground(UiTheme.AUTH_TEXT);
        usernameLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        usernameLabel.setForeground(UiTheme.AUTH_MUTED);
        welcome.add(welcomeLabel, BorderLayout.CENTER);
        welcome.add(usernameLabel, BorderLayout.SOUTH);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 23, 0);
        content.add(welcome, c);

        JPanel actions = UiTheme.authCard();
        actions.setLayout(new GridBagLayout());
        GridBagConstraints a = new GridBagConstraints();
        a.gridx = 0;
        a.gridy = 0;
        a.gridwidth = 2;
        a.weightx = 1;
        a.fill = GridBagConstraints.HORIZONTAL;
        a.insets = new Insets(0, 0, 16, 0);
        JLabel playHeading = UiTheme.authHeading("Masuk ke Permainan", 21);
        actions.add(playHeading, a);

        a.gridy = 1;
        a.gridwidth = 1;
        a.weightx = 1;
        a.insets = new Insets(0, 0, 0, 8);
        UiTheme.styleAuthButton(createRoomButton, true);
        createRoomButton.setPreferredSize(new Dimension(180, 48));
        actions.add(createRoomButton, a);
        a.gridx = 1;
        a.insets = new Insets(0, 8, 0, 0);
        UiTheme.styleAuthInput(roomCodeField);
        roomCodeField.setToolTipText("Masukkan kode room");
        roomCodeField.setPreferredSize(new Dimension(190, 48));
        actions.add(roomCodeField, a);
        a.gridx = 2;
        a.weightx = 0;
        a.insets = new Insets(0, 8, 0, 0);
        UiTheme.styleAuthButton(joinRoomButton, false);
        joinRoomButton.setPreferredSize(new Dimension(140, 48));
        actions.add(joinRoomButton, a);

        c.gridy = 2;
        c.insets = new Insets(0, 0, 19, 0);
        content.add(actions, c);

        statusLabel.setForeground(UiTheme.AUTH_MUTED);
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(UiTheme.AUTH_BORDER, 1, true),
                new EmptyBorder(11, 13, 11, 13)));

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(statusLabel, BorderLayout.CENTER);
        c.gridy = 3;
        c.insets = new Insets(16, 0, 0, 0);
        content.add(footer, c);
        return content;
    }

    private static void runCallback(Runnable callback) {
        if (callback != null) {
            callback.run();
        }
    }

    public void updateAccount(String username) {
        String display = username == null || username.trim().isEmpty() ? "Pemain" : username.trim();
        welcomeLabel.setText("Selamat datang");
        usernameLabel.setText(display + "  ·  Siapkah kamu menghadapi malam?");
    }

    /** Mengubah ikon Profile sesuai avatar villager pilihan akun. */
    public void setProfileAvatarIndex(int avatarIndex) {
        ImageIcon avatar = UiTheme.loadVillagerAvatarByIndex(avatarIndex, 42);
        profileButton.setIcon(avatar == null ? fallbackProfileIcon : avatar);
        profileButton.setToolTipText("Profile pemain — Avatar " + avatarIndex);
    }

    public String getRoomCode() {
        return roomCodeField.getText().trim();
    }

    public void setStatus(String message, boolean error) {
        statusLabel.setText(message == null || message.trim().isEmpty() ? " " : message);
        statusLabel.setForeground(error ? UiTheme.AUTH_ERROR : UiTheme.AUTH_SUCCESS);
    }

    public void setBusy(boolean busy) {
        createRoomButton.setEnabled(!busy);
        joinRoomButton.setEnabled(!busy);
        roomCodeField.setEnabled(!busy);
        logoutButton.setEnabled(!busy);
        profileButton.setEnabled(!busy);
    }

    public void setOnCreateRoom(Runnable onCreateRoom) {
        this.onCreateRoom = onCreateRoom;
    }

    public void setOnJoinRoom(Runnable onJoinRoom) {
        this.onJoinRoom = onJoinRoom;
    }

    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    public void setOnProfile(Runnable onProfile) {
        this.onProfile = onProfile;
    }

    private static final class ProfileAvatarIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 42;
        }

        @Override
        public int getIconHeight() {
            return 42;
        }

        @Override
        public void paintIcon(java.awt.Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(17, 26, 51, 210));
            g.fillOval(x + 1, y + 1, 40, 40);
            g.setColor(new Color(158, 173, 202));
            g.drawOval(x + 1, y + 1, 40, 40);
            g.drawOval(x + 14, y + 8, 14, 14);
            g.drawArc(x + 9, y + 20, 24, 19, 0, 180);
            g.dispose();
        }
    }
}
