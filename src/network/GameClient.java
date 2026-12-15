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

    private GameClientListener listener;

    public GameClient() {
        connected = false;
    }

    public synchronized void setListener(GameClientListener listener) {
        this.listener = listener;
    }

    public synchronized void connect(String host, int port) throws IOException {
        if (connected) {
            return;
        }

        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);

        reader = new BufferedReader(
            new InputStreamReader(
                socket.getInputStream(),
                StandardCharsets.UTF_8
            )
        );

        writer = new PrintWriter(
            socket.getOutputStream(),
            true,
            StandardCharsets.UTF_8
        );

        connected = true;

        readerThread = new Thread(
            this,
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
        String line;

        try {
            while (connected && (line = reader.readLine()) != null) {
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
            disconnect();

            GameClientListener currentListener = listener;

            if (currentListener != null) {
                currentListener.onDisconnected("Koneksi ke Host terputus.");
            }
        }
    }

    public synchronized void disconnect() {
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