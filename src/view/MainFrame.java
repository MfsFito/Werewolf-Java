package view;

import java.awt.*;
import javax.swing.*;
import model.PlayerAccount;
import network.GameClient;

public final class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final String LOGIN_CARD = "LOGIN";
    private static final String LOBBY_CARD = "LOBBY";
    private static final String GAME_CARD = "GAME";

    private final CardLayout cardLayout;
    private final JPanel cardPanel;
    private final LoginPanel loginPanel;
    private transient PlayerAccount currentAccount;
    private transient GameClient gameClient;
    private JPanel lobbyPanel;
    private JPanel gamePanel;
    private transient Runnable hostModeStarter;

    public MainFrame() {
        super("Werewolf: Hollow Night");
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        loginPanel = new LoginPanel();
        cardPanel.add(loginPanel, LOGIN_CARD);

        setLayout(new BorderLayout());
        add(cardPanel, BorderLayout.CENTER);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        showLogin();
    }

    public void showLogin() {
        currentAccount = null;
        loginPanel.clearPasswordFields();
        cardLayout.show(cardPanel, LOGIN_CARD);
    }

    public void showLobby() {
        showConfiguredPanel(lobbyPanel, LOBBY_CARD, "Lobby panel has not been configured.");
    }

    public void showLobby(JPanel panel) {
        lobbyPanel = requirePanel(panel);
        addOrReplaceCard(lobbyPanel, LOBBY_CARD);
        showLobby();
    }

    public void showGame() {
        showConfiguredPanel(gamePanel, GAME_CARD, "Game panel has not been configured.");
    }

    public void showGame(JPanel panel) {
        gamePanel = requirePanel(panel);
        addOrReplaceCard(gamePanel, GAME_CARD);
        showGame();
    }

    public boolean hasLobbyPanel() {
        return lobbyPanel != null;
    }

    public void startHostMode() {
        if (hostModeStarter == null) {
            throw new IllegalStateException("Host mode has not been connected to HostController.");
        }
        hostModeStarter.run();
    }

    public LoginPanel getLoginPanel() {
        return loginPanel;
    }

    public PlayerAccount getCurrentAccount() {
        return currentAccount;
    }

    public void setCurrentAccount(PlayerAccount currentAccount) {
        this.currentAccount = currentAccount;
    }

    public GameClient getGameClient() {
        return gameClient;
    }

    public void setGameClient(GameClient gameClient) {
        this.gameClient = gameClient;
    }

    public void setHostModeStarter(Runnable hostModeStarter) {
        this.hostModeStarter = hostModeStarter;
    }

    private void addOrReplaceCard(JPanel panel, String cardName) {
        if (panel.getParent() == cardPanel) {
            cardPanel.remove(panel);
        }
        cardPanel.add(panel, cardName);
        cardPanel.revalidate();
        cardPanel.repaint();
    }

    private void showConfiguredPanel(JPanel panel, String cardName, String errorMessage) {
        if (panel == null) {
            throw new IllegalStateException(errorMessage);
        }
        cardLayout.show(cardPanel, cardName);
    }

    private static JPanel requirePanel(JPanel panel) {
        if (panel == null) {
            throw new IllegalArgumentException("Panel must not be null.");
        }
        return panel;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            GameClient client = new GameClient();
            new controller.LoginController(client, frame, frame.getLoginPanel());
            frame.setVisible(true);
        });
    }
}
