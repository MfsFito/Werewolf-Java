package controller;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import model.PlayerAccount;
import model.enums.AccountStatus;
import network.GameClient;
import view.LoginPanel;
import view.MainFrame;

public final class LoginController {
    private final GameClient client;
    private final MainFrame mainFrame;
    private final LoginPanel loginPanel;
    private volatile boolean connectedToHost;
    private int nextRequestId;

    public LoginController(GameClient client, MainFrame mainFrame, LoginPanel loginPanel) {
        if (client == null || mainFrame == null || loginPanel == null) {
            throw new IllegalArgumentException("Client, main frame, and login panel are required.");
        }
        this.client = client;
        this.mainFrame = mainFrame;
        this.loginPanel = loginPanel;
        this.connectedToHost = false;
        this.nextRequestId = 1;
        mainFrame.setGameClient(client);
        client.setMessageListener(this::handleServerMessage);
        loginPanel.getLoginButton().addActionListener(event -> loginFromForm());
        loginPanel.getRegisterButton().addActionListener(event -> registerFromForm());
    }

    public boolean connectToHost(String ip, int port) {
        if (ip == null || ip.trim().isEmpty() || port < 1 || port > 65535) {
            return false;
        }
        if (SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Host connections must run outside the Swing EDT.");
        }
        return client.connect(ip.trim(), port);
    }

    public void login(String username, char[] password) {
        if (username == null || username.trim().isEmpty() || password == null || password.length == 0) {
            loginPanel.showMessage("Username dan password wajib diisi.");
            return;
        }
        if (!validateConnectionFields()) {
            return;
        }
        submitRequest("LOGIN", encode(username.trim()) + ":" + encode(password));
    }

    public void register(String username, String displayName, char[] password) {
        if (username == null || username.trim().isEmpty()
                || displayName == null || displayName.trim().isEmpty()
                || password == null || password.length < 6) {
            loginPanel.showMessage("Lengkapi data dan gunakan password minimal 6 karakter.");
            return;
        }
        if (!validateConnectionFields()) {
            return;
        }
        submitRequest(
                "REGISTER",
                encode(username.trim()) + ":" + encode(displayName.trim()) + ":" + encode(password));
    }

    public void register(String username, char[] password) {
        register(username, username, password);
    }

    public void logout() {
        connectedToHost = false;
        loginPanel.setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                client.disconnect();
                return null;
            }

            @Override
            protected void done() {
                loginPanel.setBusy(false);
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    loginPanel.showMessage("Proses logout terhenti sebelum selesai.");
                } catch (ExecutionException e) {
                    loginPanel.showMessage("Koneksi Host gagal ditutup dengan benar.");
                }
            }
        }.execute();
        mainFrame.setCurrentAccount(null);
        loginPanel.clearPasswordFields();
        mainFrame.showLogin();
    }

    public void handleServerMessage(String message) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> handleServerMessage(message));
            return;
        }
        if (message == null) {
            loginPanel.showMessage("Host mengirim respons kosong.");
            return;
        }
        String[] parts = message.split("\\|", 3);
        if (parts.length == 3 && "v1".equals(parts[0]) && "LOGIN_OK".equals(parts[1])) {
            handleLoginSuccess(parts[2]);
        } else if (parts.length >= 2 && "v1".equals(parts[0]) && "REGISTER_OK".equals(parts[1])) {
            loginPanel.clearPasswordFields();
            loginPanel.showMessage("Akun berhasil dibuat. Silakan masuk.");
        } else if (parts.length == 3 && "v1".equals(parts[0]) && "ERROR".equals(parts[1])) {
            loginPanel.showMessage(parts[2].isEmpty() ? "Permintaan ditolak oleh Host." : parts[2]);
        } else {
            loginPanel.showMessage("Format respons Host tidak dikenali.");
        }
    }

    private void loginFromForm() {
        char[] password = loginPanel.getPassword();
        try {
            login(loginPanel.getUsername(), password);
        } catch (IllegalArgumentException e) {
            loginPanel.showMessage(e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            loginPanel.clearPasswordFields();
        }
    }

    private void registerFromForm() {
        char[] password = loginPanel.getRegisterPassword();
        char[] confirmation = loginPanel.getConfirmPassword();
        try {
            if (!Arrays.equals(password, confirmation)) {
                loginPanel.showMessage("Konfirmasi password tidak cocok.");
                return;
            }
            register(loginPanel.getRegisterUsername(), loginPanel.getDisplayName(), password);
        } catch (IllegalArgumentException e) {
            loginPanel.showMessage(e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            loginPanel.clearPasswordFields();
        }
    }

    private boolean validateConnectionFields() {
        try {
            int port = loginPanel.getPort();
            if (loginPanel.getServerIp().isEmpty() || port < 1 || port > 65535) {
                throw new IllegalArgumentException("Alamat Host dan port harus valid.");
            }
            return true;
        } catch (IllegalArgumentException e) {
            loginPanel.showMessage(e.getMessage());
            return false;
        }
    }

    private synchronized int getNextRequestId() {
        return nextRequestId++;
    }

    private void submitRequest(String type, String payload) {
        String host = loginPanel.getServerIp();
        int port;
        try {
            port = loginPanel.getPort();
        } catch (IllegalArgumentException e) {
            loginPanel.showMessage(e.getMessage());
            return;
        }
        if (host.isEmpty()) {
            loginPanel.showMessage("Alamat Host wajib diisi.");
            return;
        }

        String request = "v1|" + type + "|0|0|" + getNextRequestId() + "|" + payload;
        loginPanel.setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (!connectedToHost) {
                    if (!connectToHost(host, port)) {
                        throw new IllegalStateException("Tidak dapat terhubung ke Host. Periksa IP dan port.");
                    }
                    connectedToHost = true;
                }
                client.send(request);
                return null;
            }

            @Override
            protected void done() {
                loginPanel.setBusy(false);
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    loginPanel.showMessage("Permintaan dibatalkan sebelum selesai.");
                } catch (ExecutionException e) {
                    connectedToHost = false;
                    Throwable cause = e.getCause();
                    loginPanel.showMessage(
                            cause == null || cause.getMessage() == null
                                    ? "Permintaan ke Host gagal."
                                    : cause.getMessage());
                }
            }
        }.execute();
    }

    private void handleLoginSuccess(String payload) {
        try {
            String[] fields = payload.split(":", -1);
            if (fields.length != 3) {
                throw new IllegalArgumentException("Invalid login response payload.");
            }
            int accountId = Integer.parseInt(fields[0]);
            String username = decode(fields[1]);
            String displayName = decode(fields[2]);
            if (accountId <= 0 || username.isEmpty() || displayName.isEmpty()) {
                throw new IllegalArgumentException("Invalid account details.");
            }
            PlayerAccount account = new PlayerAccount(
                    accountId, username, displayName, null, null, AccountStatus.ACTIVE, null);
            mainFrame.setCurrentAccount(account);
            if (mainFrame.hasLobbyPanel()) {
                mainFrame.showLobby();
                loginPanel.showMessage("Berhasil masuk.");
            } else {
                loginPanel.showMessage("Berhasil masuk, tetapi panel Lobby belum dihubungkan.");
            }
        } catch (IllegalArgumentException e) {
            loginPanel.showMessage("Data akun dari Host tidak valid.");
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(char[] value) {
        ByteBuffer encoded;
        try {
            encoded = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(value));
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("Password contains invalid characters.", e);
        }

        byte[] bytes = new byte[encoded.remaining()];
        encoded.get(bytes);
        try {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
            if (encoded.hasArray()) {
                Arrays.fill(encoded.array(), (byte) 0);
            }
        }
    }

    private static String decode(String value) {
        byte[] bytes = Base64.getUrlDecoder().decode(value);
        try {
            return new String(bytes, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }
}
