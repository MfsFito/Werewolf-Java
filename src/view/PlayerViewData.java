// TIO

package view;

public class PlayerViewData {

    private final int id;
    private final String name;
    private final String connection;
    private boolean alive;
    private final boolean host;
    private String role;

    public PlayerViewData(
            int id,
            String name,
            String connection,
            boolean alive,
            boolean host,
            String role
    ) {
        this.id = id;
        this.name = name == null ? "Pemain" : name;
        this.connection = connection == null ? "DISCONNECTED" : connection;
        this.alive = alive;
        this.host = host;
        this.role = role == null ? "UNKNOWN" : role;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getConnection() {
        return connection;
    }

    public boolean isConnected() {
        return "CONNECTED".equals(connection);
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public boolean isHost() {
        return host;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role == null ? "UNKNOWN" : role;
    }

    @Override
    public String toString() {
        return name;
    }
}
