package view;

public class PlayerViewData {

    private final int id;
    private final String name;
    private final String username;
    private final String connection;
    private boolean alive;
    private final boolean host;
    private String role;
    private int avatarIndex;

    /** Konstruktor lama dipertahankan agar GamePanel milik anggota lain tetap kompatibel. */
    public PlayerViewData(
            int id,
            String name,
            String connection,
            boolean alive,
            boolean host,
            String role
    ) {
        this(id, name, name, connection, alive, host, role, defaultAvatar(id));
    }

    public PlayerViewData(
            int id,
            String name,
            String username,
            String connection,
            boolean alive,
            boolean host,
            String role,
            int avatarIndex
    ) {
        this.id = id;
        this.name = name == null ? "Pemain" : name;
        this.username = username == null || username.trim().isEmpty()
            ? this.name
            : username;
        this.connection = connection == null ? "DISCONNECTED" : connection;
        this.alive = alive;
        this.host = host;
        this.role = role == null ? "UNKNOWN" : role;
        this.avatarIndex = avatarIndex >= 1 && avatarIndex <= 12
            ? avatarIndex
            : defaultAvatar(id);
    }

    private static int defaultAvatar(int id) {
        return Math.floorMod(id - 1, 12) + 1;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getUsername() { return username; }
    public String getConnection() { return connection; }
    public boolean isConnected() { return "CONNECTED".equals(connection); }
    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }
    public boolean isHost() { return host; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role == null ? "UNKNOWN" : role; }
    public int getAvatarIndex() { return avatarIndex; }
    public void setAvatarIndex(int avatarIndex) {
        if (avatarIndex >= 1 && avatarIndex <= 12) {
            this.avatarIndex = avatarIndex;
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
