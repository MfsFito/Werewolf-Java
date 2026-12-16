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
import view.UiTheme;

public final class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = new JButton("Masuk ke Gerbang Desa");
    private final JButton registerLink = new JButton("Daftar Warga Baru");
    private final JButton backButton = new JButton("Kembali ke Mode");
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.LEFT);
    private final JPanel messageBox = createMessageBox();
    private final JProgressBar progressBar = new JProgressBar();
    private Runnable onLogin;
    private Runnable onRegister;
    private Runnable onBack;

    public LoginPanel() {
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
        content.add(buildLoginCard(), outer);
        JPanel backdrop = UiTheme.createAuthBackdrop();
        backdrop.add(content);
        add(backdrop, BorderLayout.CENTER);

        loginButton.addActionListener(event -> runCallback(onLogin));
        passwordField.addActionListener(event -> runCallback(onLogin));
        registerLink.addActionListener(event -> runCallback(onRegister));
        backButton.addActionListener(event -> runCallback(onBack));
        clearMessageWhenEdited(usernameField);
        clearMessageWhenEdited(passwordField);
    }

    private JPanel buildLoginCard() {
        JPanel card = UiTheme.authCard();
        card.setLayout(new BorderLayout(0, 17));
        card.setPreferredSize(new Dimension(520, 530));

        JPanel header = new JPanel(new BorderLayout(14, 4));
        header.setOpaque(false);
        JLabel moon = new JLabel("●", SwingConstants.CENTER);
        moon.setOpaque(true);
        moon.setBackground(new java.awt.Color(38, 54, 91));
        moon.setForeground(new java.awt.Color(225, 233, 247));
        moon.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 35));
        moon.setPreferredSize(new Dimension(60, 60));
        JLabel title = UiTheme.authHeading("Werewolf: Hollow Night", 25);
        JLabel tagline = UiTheme.authBody("Masuk kembali ke desa. Kabut telah menunggu.");
        JPanel titles = new JPanel(new BorderLayout(0, 5));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.CENTER);
        titles.add(tagline, BorderLayout.SOUTH);
        header.add(moon, BorderLayout.WEST);
        header.add(titles, BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(0, 3, 0, 3));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        addField(form, c, 0, "Nama Pemain", usernameField);
        addField(form, c, 2, "Kata Sandi", passwordField);
        UiTheme.styleAuthInput(usernameField);
        UiTheme.styleAuthInput(passwordField);
        c.gridy = 4;
        c.insets = new Insets(3, 0, 8, 0);
        messageBox.setVisible(false);
        form.add(messageBox, c);

        progressBar.setIndeterminate(true);
        progressBar.setStringPainted(true);
        progressBar.setString("Menghubungkan ke Server Catatan Desa...");
        progressBar.setForeground(UiTheme.AUTH_ACCENT);
        progressBar.setBackground(UiTheme.AUTH_CARD);
        progressBar.setVisible(false);
        c.gridy = 5;
        c.insets = new Insets(0, 0, 0, 0);
        form.add(progressBar, c);

        JPanel actions = new JPanel(new BorderLayout(0, 9));
        actions.setOpaque(false);
        UiTheme.styleAuthButton(loginButton, true);
        loginButton.setPreferredSize(new Dimension(100, 44));
        actions.add(loginButton, BorderLayout.NORTH);

        JPanel links = new JPanel(new BorderLayout(8, 0));
        links.setOpaque(false);
        UiTheme.styleAuthButton(registerLink, false);
        UiTheme.styleAuthButton(backButton, false);
        links.add(backButton, BorderLayout.WEST);
        links.add(registerLink, BorderLayout.EAST);
        actions.add(links, BorderLayout.SOUTH);
        card.add(form, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);

        JLabel serverStatus = new JLabel("●  Mode koneksi dipilih  ·  Siap masuk atau mendaftar");
        serverStatus.setOpaque(true);
        serverStatus.setBackground(UiTheme.AUTH_INPUT);
        serverStatus.setForeground(UiTheme.AUTH_MUTED);
        serverStatus.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(UiTheme.AUTH_BORDER, 1, true),
                new EmptyBorder(11, 14, 11, 14)));
        JPanel wrapper = new JPanel(new BorderLayout(0, 14));
        wrapper.setOpaque(false);
        wrapper.add(card, BorderLayout.CENTER);
        wrapper.add(serverStatus, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel createMessageBox() {
        JPanel box = new JPanel(new BorderLayout());
        box.setOpaque(false);
        box.setBorder(BorderFactory.createEmptyBorder());
        box.setVisible(false);
        messageLabel.setForeground(UiTheme.AUTH_ERROR);
        messageLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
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
        fieldLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        c.gridy = row;
        c.insets = new Insets(row == 0 ? 2 : 8, 0, 6, 0);
        form.add(fieldLabel, c);
        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 8, 0);
        field.setPreferredSize(new Dimension(260, 42));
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

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    public void setUsername(String username) {
        usernameField.setText(username == null ? "" : username);
    }

    public void setBusy(boolean busy) {
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        loginButton.setEnabled(!busy);
        registerLink.setEnabled(!busy);
        backButton.setEnabled(!busy);
        progressBar.setVisible(busy);
        revalidate();
    }

    public void clearPasswordFields() {
        char[] password = passwordField.getPassword();
        Arrays.fill(password, '\0');
        passwordField.setText("");
    }

    public void showMessage(String message) {
        String text = message == null ? "" : message.trim();
        boolean visible = !text.isEmpty();
        messageLabel.setText(text);
        if (visible) {
            boolean success = text.toLowerCase(java.util.Locale.ROOT).contains("berhasil");
            messageLabel.setForeground(success ? UiTheme.AUTH_SUCCESS : UiTheme.AUTH_ERROR);
            messageBox.setOpaque(true);
            messageBox.setBackground(success ? new java.awt.Color(19, 43, 40) : new java.awt.Color(38, 27, 44));
            messageBox.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(success ? UiTheme.AUTH_SUCCESS : new java.awt.Color(131, 57, 78), 1, true),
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

    public void setOnLogin(Runnable onLogin) {
        this.onLogin = onLogin;
    }

    public void setOnRegister(Runnable onRegister) {
        this.onRegister = onRegister;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }
}
