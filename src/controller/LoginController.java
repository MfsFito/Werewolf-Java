package controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import model.PlayerAccount;
import model.enums.AccountStatus;
import view.MainFrame;
import view.page.LoginPanel;

public final class LoginController implements ClientController.AuthListener {
    private static final String ONLINE_DISCOVERY_URL =
            "https://8080-agrgbtkaebt7b2jdv3pfvoyp2a.instabox.tech/endpoint.txt";

    private final ClientController clientController;
    private final MainFrame mainFrame;
    private final LoginPanel loginPanel;
    private String lastUsername = "";

    public LoginController(ClientController clientController, MainFrame mainFrame, LoginPanel loginPanel) {
        if (clientController == null || mainFrame == null || loginPanel == null) {
            throw new IllegalArgumentException("ClientController, main frame, and login panel are required.");
        }
        this.clientController = clientController;
        this.mainFrame = mainFrame;
        this.loginPanel = loginPanel;
        mainFrame.setGameClient(clientController.getGameClient());
        clientController.setAuthListener(this);

        loginPanel.setOnLogin(() -> loginFromForm());
        loginPanel.setOnRegister(() -> registerFromForm());
        loginPanel.setOnHostMode(() -> startHostServer());
    }

    public void login(String username, char[] password) {
        if (username == null || username.trim().isEmpty() || password == null || password.length == 0) {
            loginPanel.showMessage("Username dan password wajib diisi.");
            return;
        }
        if (!validateConnectionFields()) {
            return;
        }
        String cleanUsername = username.trim();
        lastUsername = cleanUsername;
        String rawPassword = new String(password);
        connectAndSend(() -> clientController.login(cleanUsername, rawPassword));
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
        String cleanUsername = username.trim();
        String cleanDisplayName = displayName.trim();
        lastUsername = cleanUsername;
        String rawPassword = new String(password);
        connectAndSend(() -> clientController.register(cleanUsername, rawPassword, cleanDisplayName));
    }

    public void register(String username, char[] password) {
        register(username, username, password);
    }

    public void logout() {
        loginPanel.setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                clientController.disconnect();
                return null;
            }

            @Override
            protected void done() {
                loginPanel.setBusy(false);
                mainFrame.setCurrentAccount(null);
                loginPanel.clearPasswordFields();
                mainFrame.showLogin();
                loginPanel.showMessage("Anda telah keluar.");
            }
        }.execute();
    }

    @Override
    public void onAuthSuccess(int playerId, String displayName) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> onAuthSuccess(playerId, displayName));
            return;
        }
        loginPanel.setBusy(false);
        loginPanel.clearPasswordFields();

        String safeName = displayName == null || displayName.isEmpty() ? lastUsername : displayName;
        String safeUser = lastUsername.isEmpty() ? safeName : lastUsername;
        PlayerAccount account = new PlayerAccount(
            Math.max(0, playerId),
            safeUser,
            safeName,
            AccountStatus.ACTIVE
        );
        mainFrame.setCurrentAccount(account);

        if (mainFrame.hasLobbyPanel()) {
            mainFrame.showLobby();
            loginPanel.showMessage("Berhasil masuk.");
        } else {
            loginPanel.showMessage("Berhasil masuk, tetapi panel Lobby belum dihubungkan.");
        }
    }

    @Override
    public void onAuthFailure(String reason) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> onAuthFailure(reason));
            return;
        }
        loginPanel.setBusy(false);
        loginPanel.showMessage(
            reason == null || reason.trim().isEmpty()
                ? "Autentikasi gagal."
                : reason
        );
    }

    private void startHostServer() {
        if (!loginPanel.isLanMode()) {
            loginPanel.showMessage("Server Host lokal hanya tersedia pada mode LAN.");
            return;
        }
        int port;
        try {
            port = loginPanel.getPort();
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("Port harus berada di antara 1 sampai 65535.");
            }
        } catch (IllegalArgumentException e) {
            loginPanel.showMessage(e.getMessage());
            return;
        }

        loginPanel.setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                mainFrame.startHostMode();
                return null;
            }

            @Override
            protected void done() {
                loginPanel.setBusy(false);
                try {
                    get();
                    loginPanel.setHostTarget("127.0.0.1", port);
                    String lanIp = getLocalLanIp();
                    loginPanel.showMessage(
                        "Server Host LAN aktif (IP LAN: " + lanIp + ", port " + port + "). Silakan masuk."
                    );
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    loginPanel.showMessage("Menjalankan server Host dibatalkan.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    loginPanel.showMessage(
                        cause == null || cause.getMessage() == null
                            ? "Gagal menjalankan server Host."
                            : cause.getMessage()
                    );
                }
            }
        }.execute();
    }

    private static String getLocalLanIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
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
        }
    }

    private boolean validateConnectionFields() {
        if (shouldAutoDiscoverOnline()) {
            return true;
        }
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

    private boolean shouldAutoDiscoverOnline() {
        if (!loginPanel.isOnlineMode()) {
            return false;
        }
        String ip = loginPanel.getServerIp();
        return ip.isEmpty() || ip.endsWith(".pinggy-free.link");
    }

    private void connectAndSend(Runnable sendAction) {
        boolean autoDiscover = shouldAutoDiscoverOnline();
        String manualHost = loginPanel.getServerIp();
        int manualPort = 0;
        if (!autoDiscover) {
            try {
                manualPort = loginPanel.getPort();
            } catch (IllegalArgumentException e) {
                loginPanel.showMessage(e.getMessage());
                return;
            }
        }

        final String initialHost = manualHost;
        final int initialPort = manualPort;

        loginPanel.setBusy(true);
        loginPanel.showMessage(
            autoDiscover
                ? "Mengambil alamat Server Online terbaru..."
                : (loginPanel.isOnlineMode()
                    ? "Menghubungkan ke Server Online..."
                    : "Menghubungkan ke Host LAN...")
        );

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                String host = initialHost;
                int port = initialPort;

                if (autoDiscover) {
                    String endpoint = fetchOnlineEndpoint();
                    int colon = endpoint.lastIndexOf(':');
                    if (colon <= 0 || colon == endpoint.length() - 1) {
                        throw new IOException("Alamat Server Online tidak valid.");
                    }
                    host = endpoint.substring(0, colon).trim();
                    try {
                        port = Integer.parseInt(endpoint.substring(colon + 1).trim());
                    } catch (NumberFormatException e) {
                        throw new IOException("Port Server Online tidak valid.");
                    }
                    String resolvedHost = host;
                    int resolvedPort = port;
                    SwingUtilities.invokeLater(() -> loginPanel.setHostTarget(resolvedHost, resolvedPort));
                }

                String targetAddress = host + ":" + port;
                if (clientController.isConnected() && !targetAddress.equals(clientController.getConnectedAddress())) {
                    clientController.disconnect();
                }
                if (!clientController.isConnected()) {
                    clientController.connect(host, port);
                }
                sendAction.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    loginPanel.setBusy(false);
                    loginPanel.showMessage("Permintaan dibatalkan sebelum selesai.");
                } catch (ExecutionException e) {
                    loginPanel.setBusy(false);
                    Throwable cause = e.getCause();
                    loginPanel.showMessage(
                        cause == null || cause.getMessage() == null
                            ? "Tidak dapat terhubung ke Host. Periksa IP dan port."
                            : cause.getMessage()
                    );
                }
            }
        }.execute();
    }

    private static String fetchOnlineEndpoint() throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(ONLINE_DISCOVERY_URL).toURL().openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setRequestMethod("GET");

        try {
            if (conn.getResponseCode() != 200) {
                throw new IOException("Server Online sedang offline. Pastikan Instabox aktif.");
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                if (line == null || line.trim().isEmpty()) {
                    throw new IOException("Alamat Server Online belum tersedia.");
                }
                return line.trim();
            }
        } finally {
            conn.disconnect();
        }
    }
}
