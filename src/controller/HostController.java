// TIO

package controller;

import java.io.IOException;

import network.GameClient;
import network.GameServer;

import service.AccountService;
import service.GameEngine;
import service.RoomService;

public class HostController {

    private final GameServer server;

    private volatile ClientController localController;

    private volatile int port;

    public HostController(
            AccountService accountService,
            RoomService roomService,
            GameEngine gameEngine
    ) {
        this.server = new GameServer(
            accountService,
            roomService,
            gameEngine
        );

        this.port = GameServer.DEFAULT_PORT;
    }

    public void startServer() throws IOException {
        startServer(GameServer.DEFAULT_PORT);
    }

    public void startServer(int port) throws IOException {
        server.startServer(port);
        this.port = port;
    }

    public ClientController connectHostPlayer() throws IOException {
        if (!server.isRunning()) {
            throw new IOException("Server belum dijalankan.");
        }

        if (localController != null) {
            localController.disconnect();
        }

        GameClient client = new GameClient();

        localController = new ClientController(client);

        // Host masuk sebagai client melalui localhost.
        localController.connect("127.0.0.1", port);

        return localController;
    }

    public void stopServer() {
        if (localController != null) {
            localController.disconnect();
            localController = null;
        }

        server.stopServer();
    }

    public boolean isServerRunning() {
        return server.isRunning();
    }

    public ClientController getLocalController() {
        return localController;
    }

    public GameServer getServer() {
        return server;
    }
}