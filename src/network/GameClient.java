// TIO

package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;

import java.net.InetSocketAddress;
import java.net.Socket;

import java.nio.charset.StandardCharsets;

public class GameClient implements Runnable {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    private Thread readerThread;

    private volatile boolean connected;
    private volatile boolean intentionalDisconnect;
    private int connectionId;

    private volatile GameClientListener listener;

    public GameClient() {
        connected = false;
        connectionId = 0;
    }

    public synchronized void setListener(GameClientListener listener) {
        this.listener = listener;
    }

    public synchronized void connect(String host, int port) throws IOException {
        if (connected) {
            return;
        }

        intentionalDisconnect = false;
        int myConnectionId = ++connectionId;
        Socket newSocket = new Socket();
        BufferedReader localReader;
        try {
            newSocket.connect(new InetSocketAddress(host, port), 5000);

            localReader = new BufferedReader(
                new InputStreamReader(
                    newSocket.getInputStream(),
                    StandardCharsets.UTF_8
                )
            );

            writer = new PrintWriter(
                newSocket.getOutputStream(),
                true,
                StandardCharsets.UTF_8
            );

            reader = localReader;
            socket = newSocket;
            connected = true;
        } catch (IOException e) {
            try {
                newSocket.close();
            } catch (IOException ignored) {
                // Socket gagal dibuka.
            }
            socket = null;
            reader = null;
            writer = null;
            connected = false;
            throw e;
        }

        readerThread = new Thread(
            () -> readLoop(myConnectionId, localReader),
            "werewolf-client-reader"
        );

        readerThread.setDaemon(true);
        readerThread.start();
    }

    public synchronized void send(NetworkMessage message) throws IOException {
        if (!connected || writer == null || message == null) {
            throw new IOException("Client belum terhubung.");
        }

        writer.println(message.toLine());

        if (writer.checkError()) {
            throw new IOException("Gagal mengirim pesan ke server.");
        }
    }

    @Override
    public void run() {
        readLoop(connectionId, this.reader);
    }

    private void readLoop(int myConnectionId, BufferedReader localReader) {
        String line;

        try {
            while (isCurrentConnection(myConnectionId) && localReader != null && (line = localReader.readLine()) != null) {
                try {
                    NetworkMessage message = ProtocolParser.parse(line);
                    GameClientListener currentListener = listener;
                    if (currentListener != null) {
                        currentListener.onMessage(message);
                    }
                } catch (IllegalArgumentException e) {
                    // Pesan tidak valid diabaikan.
                }
            }
        } catch (IOException e) {
            // Koneksi terputus.
        } finally {
            boolean shouldNotify = closeIfCurrent(myConnectionId);
            GameClientListener currentListener = listener;
            if (shouldNotify && currentListener != null) {
                currentListener.onDisconnected("Koneksi ke Host terputus.");
            }
        }
    }

    private synchronized boolean isCurrentConnection(int myConnectionId) {
        return connected && connectionId == myConnectionId;
    }

    private synchronized boolean closeIfCurrent(int myConnectionId) {
        if (connectionId != myConnectionId) {
            return false;
        }
        boolean wasIntentional = intentionalDisconnect;
        closeResources();
        return !wasIntentional;
    }

    public synchronized void disconnect() {
        connectionId++;
        intentionalDisconnect = true;
        closeResources();
    }

    private synchronized void closeResources() {
        connected = false;

        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            // Koneksi sudah ditutup.
        }

        socket = null;
        reader = null;
        writer = null;
    }

    public boolean isConnected() {
        return connected;
    }
}