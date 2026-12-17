package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import model.PlayerAccount;
import network.GameClient;
import util.MusicPlayer;
import view.page.LoginPanel;
import view.page.MainMenuPanel;
import view.page.ModePanel;
import view.page.RegisterPanel;
import view.page.SplashPanel;

public final class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final String SPLASH_CARD = "SPLASH";
    private static final String MODE_CARD = "MODE";
    private static final String LOGIN_CARD = "LOGIN";
    private static final String REGISTER_CARD = "REGISTER";
    private static final String MAIN_MENU_CARD = "MAIN_MENU";
    private static final String LOBBY_CARD = "LOBBY";
    private static final String GAME_CARD = "GAME";

    private final CardLayout cardLayout;
    private final JPanel cardPanel;
    private final SplashPanel splashPanel;
    private final ModePanel modePanel;
    private final LoginPanel loginPanel;
    private final RegisterPanel registerPanel;
    private final MainMenuPanel mainMenuPanel;
    private transient PlayerAccount currentAccount;
    private transient GameClient gameClient;
    private JPanel lobbyPanel;
    private JPanel gamePanel;
    private transient Runnable hostModeStarter;
    private transient Runnable onWindowClosing;
    private transient Timer splashTimer;
    private boolean splashStarted;

    public MainFrame() {
        super("Werewolf: Hollow Night");
        ImageIcon appIcon = UiTheme.loadProjectImageIcon("icon.png");
        if (appIcon != null) {
            setIconImage(appIcon.getImage());
        }
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        splashPanel = new SplashPanel();
        modePanel = new ModePanel();
        loginPanel = new LoginPanel();
        registerPanel = new RegisterPanel();
        mainMenuPanel = new MainMenuPanel();
        cardPanel.add(splashPanel, SPLASH_CARD);
        cardPanel.add(modePanel, MODE_CARD);
        cardPanel.add(loginPanel, LOGIN_CARD);
        cardPanel.add(registerPanel, REGISTER_CARD);
        cardPanel.add(mainMenuPanel, MAIN_MENU_CARD);

        setLayout(new BorderLayout());
        add(cardPanel, BorderLayout.CENTER);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 680));
        setSize(1120, 760);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                MusicPlayer.getInstance().stop();
                if (onWindowClosing != null) {
                    onWindowClosing.run();
                }
            }
        });
        cardLayout.show(cardPanel, SPLASH_CARD);
    }

    public void startSplashScreen() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::startSplashScreen);
            return;
        }
        if (splashStarted) {
            return;
        }
        splashStarted = true;
        long startTime = System.nanoTime();
        long durationNanos = 5_000_000_000L;
        splashTimer = new Timer(40, event -> {
            long elapsed = System.nanoTime() - startTime;
            int progress = (int) Math.min(100, elapsed * 100 / durationNanos);
            splashPanel.setProgress(progress);
            if (progress >= 100) {
                splashTimer.stop();
                splashTimer = null;
                cardLayout.show(cardPanel, MODE_CARD);
                MusicPlayer.getInstance().playMenuBgm();
            }
        });
        splashTimer.start();
    }

    public void showMode() {
        currentAccount = null;
        cardLayout.show(cardPanel, MODE_CARD);
        MusicPlayer.getInstance().playMenuBgm();
    }

    public void showLogin() {
        loginPanel.clearPasswordFields();
        cardLayout.show(cardPanel, LOGIN_CARD);
        MusicPlayer.getInstance().playMenuBgm();
    }

    public void showRegister() {
        registerPanel.clearPasswordFields();
        cardLayout.show(cardPanel, REGISTER_CARD);
        MusicPlayer.getInstance().playMenuBgm();
    }

    public void showMainMenu() {
        mainMenuPanel.updateAccount(currentAccount == null ? null : currentAccount.getDisplayName());
        cardLayout.show(cardPanel, MAIN_MENU_CARD);
        MusicPlayer.getInstance().playMenuBgm();
    }

    public void setLobbyPanel(JPanel panel) {
        JPanel next = requirePanel(panel);
        replaceCard(lobbyPanel, next, LOBBY_CARD);
        lobbyPanel = next;
    }

    public void showLobby() {
        showConfiguredPanel(lobbyPanel, LOBBY_CARD, "Lobby panel has not been configured.");
        MusicPlayer.getInstance().playMenuBgm();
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

    public ModePanel getModePanel() {
        return modePanel;
    }

    public LoginPanel getLoginPanel() {
        return loginPanel;
    }

    public RegisterPanel getRegisterPanel() {
        return registerPanel;
    }

    public MainMenuPanel getMainMenuPanel() {
        return mainMenuPanel;
    }

    public PlayerAccount getCurrentAccount() {
        return currentAccount;
    }

    public void setCurrentAccount(PlayerAccount currentAccount) {
        this.currentAccount = currentAccount;
        mainMenuPanel.updateAccount(currentAccount == null ? null : currentAccount.getDisplayName());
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
