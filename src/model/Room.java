// TIO

package model;

import java.util.ArrayList;
import model.enums.RoomStatus;

public class Room {

    public static final int MIN_PLAYERS = 6;
    public static final int MAX_PLAYERS = 12;

    private final int id;
    private final String roomCode;
    private final Player hostPlayer;

    private final int maxPlayers;
    private final ArrayList<Player> players;

    private volatile RoomStatus status;

    public Room(int id, String roomCode, Player hostPlayer) {
        this(id, roomCode, hostPlayer, MAX_PLAYERS);
    }

    public Room(int id, String roomCode, Player hostPlayer, int maxPlayers) {
        if (hostPlayer == null) {
            throw new IllegalArgumentException("Host tidak boleh kosong.");
        }

        if (maxPlayers < MIN_PLAYERS || maxPlayers > MAX_PLAYERS) {
            throw new IllegalArgumentException("Kapasitas room tidak valid.");
        }

        this.id = id;
        this.roomCode = roomCode;
        this.hostPlayer = hostPlayer;
        this.maxPlayers = maxPlayers;

        this.players = new ArrayList<>();
        this.status = RoomStatus.WAITING;

        hostPlayer.setHost(true);
        players.add(hostPlayer);
    }

    public synchronized boolean addPlayer(Player player) {
        if (player == null || status != RoomStatus.WAITING) {
            return false;
        }

        if (players.size() >= maxPlayers) {
            return false;
        }

        if (findPlayerById(player.getId()) != null) {
            return false;
        }

        player.setHost(false);
        players.add(player);

        return true;
    }

    public synchronized boolean removePlayer(int playerId) {
        if (status != RoomStatus.WAITING) {
            return false;
        }

        if (playerId == hostPlayer.getId()) {
            return false;
        }

        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).getId() == playerId) {
                players.remove(i);
                return true;
            }
        }

        return false;
    }

    public synchronized Player findPlayerById(int playerId) {
        for (Player player : players) {
            if (player.getId() == playerId) {
                return player;
            }
        }

        return null;
    }

    public synchronized boolean canStart() {
        if (status != RoomStatus.WAITING) {
            return false;
        }

        if (players.size() < MIN_PLAYERS || players.size() > maxPlayers) {
            return false;
        }

        if (!hostPlayer.isConnected()) {
            return false;
        }

        for (Player player : players) {
            if (!player.isConnected()) {
                return false;
            }
        }

        return true;
    }

    public synchronized void markPlaying() {
        if (canStart()) {
            status = RoomStatus.PLAYING;
        }
    }

    public synchronized void close() {
        status = RoomStatus.CLOSED;
    }

    public synchronized void resetToWaiting() {
        if (status == RoomStatus.PLAYING) {
            status = RoomStatus.WAITING;
        }
    }

    public synchronized void removeDisconnectedPlayers() {
        for (int i = players.size() - 1; i >= 0; i--) {
            if (!players.get(i).isConnected()) {
                players.remove(i);
            }
        }
    }

    public boolean isHost(Player player) {
        return player != null
                && player.getId() == hostPlayer.getId();
    }

    public int getId() {
        return id;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public Player getHostPlayer() {
        return hostPlayer;
    }

    public int getHostPlayerId() {
        return hostPlayer.getId();
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public synchronized int getPlayerCount() {
        return players.size();
    }

    public synchronized ArrayList<Player> getPlayers() {
        return new ArrayList<>(players);
    }

    public RoomStatus getStatus() {
        return status;
    }

    public synchronized int getConnectedCount() {
        int count = 0;

        for (Player player : players) {
            if (player.isConnected()) {
                count++;
            }
        }

        return count;
    }
}