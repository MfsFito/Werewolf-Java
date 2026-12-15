// TIO

package network;

public interface GameClientListener {

    void onMessage(NetworkMessage message);

    void onDisconnected(String reason);
}