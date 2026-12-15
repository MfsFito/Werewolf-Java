package view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public final class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;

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
    private final JLabel messageLabel;

    public LoginPanel() {
        super(new BorderLayout(12, 12));
        super.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel connectionPanel = new JPanel(new GridLayout(2, 2, 8, 6));
        serverIpField = new JTextField("127.0.0.1");
        portField = new JTextField("5555");
        connectionPanel.add(new JLabel("IP Host"));
        connectionPanel.add(new JLabel("Port TCP"));
        connectionPanel.add(serverIpField);
        connectionPanel.add(portField);
        add(connectionPanel, BorderLayout.NORTH);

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

    public JButton getLoginButton() {
        return loginButton;
    }

    public JButton getRegisterButton() {
        return registerButton;
    }

    public void showMessage(String message) {
        messageLabel.setText(message == null || message.trim().isEmpty() ? " " : message);
    }

    public void setBusy(boolean busy) {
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
