package view;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import model.PlayerAccount;
import network.GameClient;
import view.page.LoginPanel;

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
    private transient Runnable onWindowClosing;

    public MainFrame() {
        super("Werewolf: Hollow Night");
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        loginPanel = new LoginPanel();
        cardPanel.add(loginPanel, LOGIN_CARD);

        setLayout(new BorderLayout());
        add(cardPanel, BorderLayout.CENTER);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 620));
        setSize(1120, 700);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (onWindowClosing != null) {
                    onWindowClosing.run();
                }
            }
        });
        showLogin();
    }

    public void showLogin() {
        currentAccount = null;
        loginPanel.clearPasswordFields();
        cardLayout.show(cardPanel, LOGIN_CARD);
    }

    public void setLobbyPanel(JPanel panel) {
        JPanel next = requirePanel(panel);
        replaceCard(lobbyPanel, next, LOBBY_CARD);
        lobbyPanel = next;
    }

    public void showLobby() {
        showConfiguredPanel(lobbyPanel, LOBBY_CARD, "Lobby panel has not been configured.");
    }

    public void showLobby(JPanel panel) {
        setLobbyPanel(panel);
        showLobby();
    }

    public void setGamePanel(JPanel panel) {
        JPanel next = requirePanel(panel);
        replaceCard(gamePanel, next, GAME_CARD);
        gamePanel = next;
    }

    public void showGame() {
        showConfiguredPanel(gamePanel, GAME_CARD, "Game panel has not been configured.");
    }

    public void showGame(JPanel panel) {
        setGamePanel(panel);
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

    public void setOnWindowClosing(Runnable onWindowClosing) {
        this.onWindowClosing = onWindowClosing;
    }

    private void replaceCard(JPanel previousPanel, JPanel newPanel, String cardName) {
        if (previousPanel != null && previousPanel.getParent() == cardPanel) {
            cardPanel.remove(previousPanel);
        }
        if (newPanel.getParent() == cardPanel) {
            cardPanel.remove(newPanel);
        }
        cardPanel.add(newPanel, cardName);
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
}
