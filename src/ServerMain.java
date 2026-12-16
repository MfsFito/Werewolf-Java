import controller.HostController;
import dao.MatchDaoImpl;
import java.io.IOException;
import network.GameServer;
import service.AccountService;
import service.ChatService;
import service.GameEngine;
import service.RoomService;

public class ServerMain {

    public static void main(String[] args) {
        int port = parsePort(args);
        if (port < 1 || port > 65535) {
            System.err.println("Port tidak valid. Gunakan angka 1 sampai 65535.");
            return;
        }

        AccountService accountService = new AccountService();
        RoomService roomService = new RoomService();
        GameEngine gameEngine = new GameEngine(null, new ChatService(), new MatchDaoImpl());
        HostController hostController = new HostController(accountService, roomService, gameEngine);

        try {
            hostController.startServer(port);
        } catch (IOException e) {
            System.err.println("Gagal menjalankan server di port " + port + ": " + e.getMessage());
            return;
        }

        Object shutdownLock = new Object();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            hostController.stopServer();
            synchronized (shutdownLock) {
                shutdownLock.notifyAll();
            }
            System.out.println("Server Werewolf dihentikan.");
        }, "werewolf-server-shutdown"));

        System.out.println("Werewolf: Hollow Night Dedicated Server aktif di port " + port + ".");
        System.out.println("Tekan Ctrl+C untuk menghentikan server.");

        synchronized (shutdownLock) {
            while (hostController.isServerRunning()) {
                try {
                    shutdownLock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    hostController.stopServer();
                    break;
                }
            }
        }
    }

    private static int parsePort(String[] args) {
        if (args == null || args.length == 0) {
            return GameServer.DEFAULT_PORT;
        }
        try {
            return Integer.parseInt(args[0].trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
