package view.page;

import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import view.RoundedButton;
import view.UiTheme;

public final class RegisterPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JTextField usernameField = new JTextField();
    private final JTextField displayNameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();
    private final RoundedButton registerButton = new RoundedButton("Daftarkan Akun");
    private final RoundedButton loginLink = new RoundedButton("Sudah punya akun? Masuk");
    private final RoundedButton backButton = new RoundedButton("Kembali");
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.LEFT);
    private final JPanel messageBox = createMessageBox();
    private final JProgressBar progressBar = new JProgressBar();
    private Runnable onRegister;
    private Runnable onLogin;
    private Runnable onBack;

    public RegisterPanel() {
        super(new BorderLayout());
        setOpaque(false);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints outer = new GridBagConstraints();
        outer.gridx = 0;
        outer.gridy = 0;
        outer.weightx = 1;
        outer.weighty = 1;
        outer.fill = GridBagConstraints.NONE;
        content.add(buildRegisterCard(), outer);

        JPanel backdrop = UiTheme.createAuthBackdrop();
        backdrop.add(content);
        add(backdrop, BorderLayout.CENTER);

        registerButton.addActionListener(event -> runCallback(onRegister));
        confirmPasswordField.addActionListener(event -> runCallback(onRegister));
        loginLink.addActionListener(event -> runCallback(onLogin));
        backButton.addActionListener(event -> runCallback(onBack));
        clearMessageWhenEdited(usernameField);
        clearMessageWhenEdited(displayNameField);
        clearMessageWhenEdited(passwordField);
        clearMessageWhenEdited(confirmPasswordField);
    }

    private JPanel buildRegisterCard() {
        JPanel card = UiTheme.authCard();
        card.setLayout(new BorderLayout(0, 15));
        card.setPreferredSize(new Dimension(560, 610));

        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        javax.swing.ImageIcon appIcon = UiTheme.loadAppIcon(48);
        if (appIcon != null) {
            header.add(new JLabel(appIcon, SwingConstants.CENTER), BorderLayout.WEST);
        }
        JPanel headerText = new JPanel(new BorderLayout(0, 4));
        headerText.setOpaque(false);
        headerText.add(UiTheme.authHeading("Daftar Warga Baru", 24), BorderLayout.CENTER);
        headerText.add(UiTheme.authBody("Buat akun untuk memasuki desa Werewolf: Hollow Night."), BorderLayout.SOUTH);
        header.add(headerText, BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        addField(form, c, 0, "Username", usernameField);
        addField(form, c, 2, "Nama Tampilan", displayNameField);
        addField(form, c, 4, "Kata Sandi (minimal 6 karakter)", passwordField);
        addField(form, c, 6, "Konfirmasi Kata Sandi", confirmPasswordField);

        UiTheme.styleAuthInput(usernameField);
        UiTheme.styleAuthInput(displayNameField);
        UiTheme.styleAuthInput(passwordField);
        UiTheme.styleAuthInput(confirmPasswordField);

        c.gridy = 8;
        c.insets = new Insets(3, 0, 8, 0);
        messageBox.setVisible(false);
        form.add(messageBox, c);

        progressBar.setIndeterminate(true);
        progressBar.setStringPainted(true);
        progressBar.setString("Mendaftarkan akun...");
        progressBar.setForeground(UiTheme.AUTH_ACCENT);
        progressBar.setBackground(UiTheme.AUTH_CARD);
        progressBar.setVisible(false);
        c.gridy = 9;
        c.insets = new Insets(0, 0, 0, 0);
        form.add(progressBar, c);
        card.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(8, 9));
        actions.setOpaque(false);
        UiTheme.styleAuthButton(registerButton, true);
        UiTheme.styleAuthButton(loginLink, false);
        UiTheme.styleAuthButton(backButton, false);
        actions.add(registerButton, BorderLayout.NORTH);
        JPanel links = new JPanel(new BorderLayout(8, 0));
        links.setOpaque(false);
        links.add(backButton, BorderLayout.WEST);
        links.add(loginLink, BorderLayout.EAST);
        actions.add(links, BorderLayout.SOUTH);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createMessageBox() {
        JPanel box = new JPanel(new BorderLayout());
        box.setOpaque(false);
        box.setBorder(BorderFactory.createEmptyBorder());
        box.setVisible(false);
        messageLabel.setForeground(UiTheme.AUTH_ERROR);
        messageLabel.setFont(UiTheme.uiFont(java.awt.Font.PLAIN, 12));
        box.add(messageLabel, BorderLayout.CENTER);
        return box;
    }

    private void clearMessageWhenEdited(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                showMessage("");
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                showMessage("");
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                showMessage("");
            }
        });
    }

    private static void addField(JPanel form, GridBagConstraints c, int row, String label, JTextField field) {
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setForeground(UiTheme.AUTH_MUTED);
        fieldLabel.setFont(UiTheme.uiFont(java.awt.Font.BOLD, 12));
        c.gridy = row;
        c.insets = new Insets(row == 0 ? 2 : 5, 0, 4, 0);
        form.add(fieldLabel, c);
        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 3, 0);
        field.setPreferredSize(new Dimension(270, 38));
        form.add(field, c);
    }

    private static void runCallback(Runnable callback) {
        if (callback != null) {
            callback.run();
        }
    }

    public String getUsername() {
        return usernameField.getText().trim();
    }

    public String getDisplayName() {
        return displayNameField.getText().trim();
    }

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    public char[] getConfirmPassword() {
        return confirmPasswordField.getPassword();
    }

    public void setUsername(String username) {
        usernameField.setText(username == null ? "" : username);
    }

    public void setBusy(boolean busy) {
        usernameField.setEnabled(!busy);
        displayNameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        confirmPasswordField.setEnabled(!busy);
        registerButton.setEnabled(!busy);
        loginLink.setEnabled(!busy);
        backButton.setEnabled(!busy);
        progressBar.setVisible(busy);
        revalidate();
    }

    public void clearPasswordFields() {
        char[] password = passwordField.getPassword();
        char[] confirmation = confirmPasswordField.getPassword();
        Arrays.fill(password, '\0');
        Arrays.fill(confirmation, '\0');
        passwordField.setText("");
        confirmPasswordField.setText("");
    }

    public void clearFields() {
        usernameField.setText("");
        displayNameField.setText("");
        clearPasswordFields();
    }

    public void showMessage(String message) {
        String text = message == null ? "" : message.trim();
        boolean visible = !text.isEmpty();
        messageLabel.setText(text);
        if (visible) {
            boolean success = text.toLowerCase(java.util.Locale.ROOT).contains("berhasil");
            messageLabel.setForeground(success ? UiTheme.AUTH_SUCCESS : UiTheme.AUTH_ERROR);
            messageBox.setOpaque(true);
            messageBox.setBackground(success ? UiTheme.GAME_SAGE_DEEP : UiTheme.GAME_CRIMSON_CARD);
            messageBox.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(success ? UiTheme.GAME_SAGE : UiTheme.GAME_CRIMSON_BRIGHT, 1, true),
                    new EmptyBorder(9, 10, 9, 10)));
        } else {
            messageBox.setOpaque(false);
            messageBox.setBorder(BorderFactory.createEmptyBorder());
        }
        messageBox.setVisible(visible);
        Container parent = messageBox.getParent();
        if (parent != null) {
            parent.revalidate();
            parent.repaint();
        }
        revalidate();
        repaint();
    }

    public void setOnRegister(Runnable onRegister) {
        this.onRegister = onRegister;
    }

    public void setOnLogin(Runnable onLogin) {
        this.onLogin = onLogin;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }
}
