// TIO

package model;

import model.enums.ConnectionStatus;
import model.roles.Role;

public class Player {

    private final int id;
    private final PlayerAccount account;
    private String displayName;

    private boolean isHost;
    private boolean alive;

    private ConnectionStatus connectionStatus;
    private Role role;

    public Player(
            int id,
            PlayerAccount account,
            String displayName,
            boolean isHost
    ) {
        this.id = id;
        this.account = account;
        this.displayName = displayName;
        this.isHost = isHost;

        this.alive = true;
        this.connectionStatus = ConnectionStatus.CONNECTED;
        this.role = null;
    }

    public int getId() {
        return id;
    }

    public PlayerAccount getAccount() {
        return account;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        if (displayName != null && !displayName.trim().isEmpty()) {
            this.displayName = displayName.trim();
        }
    }

    public boolean isHost() {
        return isHost;
    }

    public void setHost(boolean isHost) {
        this.isHost = isHost;
    }

    public boolean isAlive() {
        return alive;
    }

    public void eliminate() {
        alive = false;
    }

    public ConnectionStatus getConnectionStatus() {
        return connectionStatus;
    }

    public void setConnectionStatus(ConnectionStatus connectionStatus) {
        if (connectionStatus != null) {
            this.connectionStatus = connectionStatus;
        }
    }

    public boolean isConnected() {
        return connectionStatus == ConnectionStatus.CONNECTED;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return displayName;
    }
}