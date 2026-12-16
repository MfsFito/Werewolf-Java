package view.page;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public final class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JRadioButton onlineModeRadio;
    private final JRadioButton lanModeRadio;
    private final JLabel serverIpLabel;
    private final JTextField serverIpField;
    private final JTextField portField;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JTextField registerUsernameField;
    private final JTextField displayNameField;
    private final JPasswordField registerPasswordField;
    private final JPasswordField confirmPasswordField;
    private final JButton loginButton;
    private final JButton registerButton;
    private final JButton hostModeButton;
    private final JLabel messageLabel;

    private String savedOnlineIp = "";
    private String savedLanIp = "127.0.0.1";
    private boolean lastOnlineMode = false;
    private Runnable onLogin;
    private Runnable onRegister;
    private Runnable onHostMode;

    public LoginPanel() {
        super(new BorderLayout(12, 12));
        super.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        onlineModeRadio = new JRadioButton("Play Online (Server)");
        lanModeRadio = new JRadioButton("LAN (Hotspot / Wi-Fi)", true);
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(onlineModeRadio);
        modeGroup.add(lanModeRadio);

        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        modePanel.add(new JLabel("Mode Koneksi:"));
        modePanel.add(onlineModeRadio);
        modePanel.add(lanModeRadio);

        JPanel connectionPanel = new JPanel(new GridLayout(2, 3, 8, 6));
        serverIpLabel = new JLabel("IP Host LAN");
        serverIpField = new JTextField(savedLanIp);
        portField = new JTextField("5000");
        hostModeButton = new JButton("Jalankan Server Host");
        connectionPanel.add(serverIpLabel);
        connectionPanel.add(new JLabel("Port TCP"));
        connectionPanel.add(new JLabel("Host Lokal"));
        connectionPanel.add(serverIpField);
        connectionPanel.add(portField);
        connectionPanel.add(hostModeButton);

        JPanel topPanel = new JPanel(new BorderLayout(8, 8));
        topPanel.add(modePanel, BorderLayout.NORTH);
        topPanel.add(connectionPanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        usernameField = new JTextField();
        passwordField = new JPasswordField();
        registerUsernameField = new JTextField();
        displayNameField = new JTextField();
        registerPasswordField = new JPasswordField();
        confirmPasswordField = new JPasswordField();
        loginButton = new JButton("Masuk");
        registerButton = new JButton("Daftar");
        messageLabel = new JLabel(" ", SwingConstants.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Masuk", createLoginForm());
        tabs.addTab("Daftar", createRegistrationForm());
        add(tabs, BorderLayout.CENTER);
        add(messageLabel, BorderLayout.SOUTH);

        onlineModeRadio.addActionListener(e -> applyConnectionMode());
        lanModeRadio.addActionListener(e -> applyConnectionMode());
        loginButton.addActionListener(e -> runCallback(onLogin));
        passwordField.addActionListener(e -> runCallback(onLogin));
        registerButton.addActionListener(e -> runCallback(onRegister));
        confirmPasswordField.addActionListener(e -> runCallback(onRegister));
        hostModeButton.addActionListener(e -> runCallback(onHostMode));
        applyConnectionMode();
    }

    private static void runCallback(Runnable action) {
        if (action != null) {
            action.run();
        }
    }

    private void applyConnectionMode() {
        boolean online = isOnlineMode();
        if (online != lastOnlineMode) {
            String currentIp = serverIpField.getText().trim();
            if (lastOnlineMode) {
                savedOnlineIp = currentIp;
            } else {
                savedLanIp = currentIp;
            }
            lastOnlineMode = online;
        }

        if (online) {
            serverIpLabel.setText("IP / Domain Server (opsional)");
            serverIpField.setText(savedOnlineIp);
            hostModeButton.setEnabled(false);
            hostModeButton.setVisible(false);
            showMessage("Mode Play Online: kosongkan IP untuk otomatis mengambil server aktif terbaru.");
            return;
        }

        serverIpLabel.setText("IP Host LAN");
        serverIpField.setText(savedLanIp.isEmpty() ? "127.0.0.1" : savedLanIp);
        hostModeButton.setVisible(true);
        hostModeButton.setEnabled(true);
        showMessage("Mode LAN: jalankan Server Host atau masukkan IP Hotspot/Wi-Fi Host.");
    }

    public boolean isOnlineMode() {
        return onlineModeRadio.isSelected();
    }

    public boolean isLanMode() {
        return lanModeRadio.isSelected();
    }

    private JPanel createLoginForm() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 4, 20, 4));
        panel.add(new JLabel("Username"));
        panel.add(usernameField);
        panel.add(new JLabel("Password"));
        panel.add(passwordField);
        panel.add(new JLabel());
        panel.add(loginButton);
        return panel;
    }

    private JPanel createRegistrationForm() {
        JPanel panel = new JPanel(new GridLayout(5, 2, 8, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 4, 20, 4));
        panel.add(new JLabel("Username"));
        panel.add(registerUsernameField);
        panel.add(new JLabel("Nama tampilan"));
        panel.add(displayNameField);
        panel.add(new JLabel("Password (min. 6 karakter)"));
        panel.add(registerPasswordField);
        panel.add(new JLabel("Konfirmasi password"));
        panel.add(confirmPasswordField);
        panel.add(new JLabel());
        panel.add(registerButton);
        return panel;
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

    public String getUsername() {
        return usernameField.getText().trim();
    }

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    public String getRegisterUsername() {
        return registerUsernameField.getText().trim();
    }

    public String getDisplayName() {
        return displayNameField.getText().trim();
    }

    public char[] getRegisterPassword() {
        return registerPasswordField.getPassword();
    }

    public char[] getConfirmPassword() {
        return confirmPasswordField.getPassword();
    }

    public void setOnLogin(Runnable onLogin) {
        this.onLogin = onLogin;
    }

    public void setOnRegister(Runnable onRegister) {
        this.onRegister = onRegister;
    }

    public void setOnHostMode(Runnable onHostMode) {
        this.onHostMode = onHostMode;
    }

    public void setHostTarget(String ip, int port) {
        serverIpField.setText(ip == null ? "127.0.0.1" : ip);
        portField.setText(String.valueOf(port));
    }

    public void showMessage(String message) {
        messageLabel.setText(message == null || message.trim().isEmpty() ? " " : message);
    }

    public void setBusy(boolean busy) {
        onlineModeRadio.setEnabled(!busy);
        lanModeRadio.setEnabled(!busy);
        serverIpField.setEnabled(!busy);
        portField.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        registerUsernameField.setEnabled(!busy);
        displayNameField.setEnabled(!busy);
        registerPasswordField.setEnabled(!busy);
        confirmPasswordField.setEnabled(!busy);
        loginButton.setEnabled(!busy);
        registerButton.setEnabled(!busy);
        hostModeButton.setEnabled(!busy && isLanMode());
    }

    public void clearPasswordFields() {
        char[] password = passwordField.getPassword();
        char[] registrationPassword = registerPasswordField.getPassword();
        char[] confirmationPassword = confirmPasswordField.getPassword();
        Arrays.fill(password, '\0');
        Arrays.fill(registrationPassword, '\0');
        Arrays.fill(confirmationPassword, '\0');
        passwordField.setText("");
        registerPasswordField.setText("");
        confirmPasswordField.setText("");
    }
}
