import controller.ClientController;
import controller.HostController;
import controller.LoginController;
import dao.MatchDaoImpl;
import java.io.IOException;
import javax.swing.SwingUtilities;
import network.GameClient;
import service.AccountService;
import service.ChatService;
import service.GameEngine;
import service.RoomService;
import view.MainFrame;
import view.page.GamePanel;
import view.page.LobbyPanel;
import util.MusicPlayer;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> startApplication());
    }

    private static void startApplication() {
        MainFrame frame = new MainFrame();
        ClientController clientController = new ClientController(new GameClient());
        LobbyPanel lobbyPanel = new LobbyPanel(clientController);
        GamePanel gamePanel = new GamePanel(clientController);
        LoginController loginController = new LoginController(clientController, frame, frame.getLoginPanel());

        final HostController[] hostHolder = new HostController[1];
        Runnable stopHostServer = () -> {
            synchronized (hostHolder) {
                if (hostHolder[0] != null) {
                    hostHolder[0].stopServer();
                    hostHolder[0] = null;
                }
            }
        };

        frame.setLobbyPanel(lobbyPanel);
        frame.setGamePanel(gamePanel);
        lobbyPanel.setOnLogout(() -> {
            clientController.leaveRoom();
            frame.getMainMenuPanel().setBusy(false);
            frame.showMainMenu();
            frame.getMainMenuPanel().setStatus("Kembali ke menu utama.", false);
        });
        frame.getMainMenuPanel().setOnLogout(() -> {
            stopHostServer.run();
            loginController.logout();
        });
        gamePanel.setOnLeaveMatch(() -> {
            clientController.disconnect();
            stopHostServer.run();
            frame.setCurrentAccount(null);
            frame.showLogin();
        });
        clientController.setOnMatchStarted(() -> frame.showGame());
        clientController.setOnReturnToLobby(() -> {
            gamePanel.stopMusic();
            frame.showLobby();
        });
        clientController.setOnRoomExited(() -> {
            gamePanel.stopMusic();
            frame.getMainMenuPanel().setBusy(false);
            frame.showMainMenu();
            frame.getMainMenuPanel().setStatus("Anda kembali ke menu utama.", false);
        });
        clientController.setOnDisconnectedToLogin(() -> {
            gamePanel.stopMusic();
            frame.setCurrentAccount(null);
            frame.showLogin();
        });

        frame.setHostModeStarter(() -> {
            synchronized (hostHolder) {
                if (hostHolder[0] != null && hostHolder[0].isServerRunning()) {
                    return;
                }
                int port = frame.getModePanel().getPort();
                AccountService accountService = new AccountService();
                RoomService roomService = new RoomService();
                GameEngine gameEngine = new GameEngine(null, new ChatService(), new MatchDaoImpl());
                HostController hostController = new HostController(accountService, roomService, gameEngine);
                try {
                    hostController.startServer(port);
                    hostHolder[0] = hostController;
                } catch (IOException e) {
                    throw new IllegalStateException("Gagal membuka server di port " + port + ": " + e.getMessage(), e);
                }
            }
        });

        frame.setOnWindowClosing(() -> {
            MusicPlayer.getInstance().stop();
            clientController.disconnect();
            stopHostServer.run();
        });

        frame.setVisible(true);
        frame.startSplashScreen();
    }
}
