// TIO

package network;

import java.util.ArrayList;
import model.ChatMessage;
import model.DeathEvent;
import model.GameState;
import model.MatchResult;
import model.Player;
import model.Room;
import model.VoteRecord;
import model.enums.GamePhase;
import model.enums.RoleType;
import model.enums.RoomStatus;
import model.roles.Role;
import service.ChatService;
import service.GameEngine;
import service.GameEventListener;
import service.RoomService;

class ServerGameBroadcaster implements GameEventListener {

    private final GameServer server;
    private final RoomService roomService;
    private final GameEngine gameEngine;
    private final ChatService chatService;

    ServerGameBroadcaster(
            GameServer server,
            RoomService roomService,
            GameEngine gameEngine,
            ChatService chatService
    ) {
        this.server = server;
        this.roomService = roomService;
        this.gameEngine = gameEngine;
        this.chatService = chatService;
    }

    void broadcastChatToAuthorizedPlayers(Room room, ChatMessage chat) {
        GameState state = gameEngine.getState();
        int matchId = state == null ? 0 : state.getMatchId();
        int phaseId = state == null ? 0 : state.getPhaseId();

        NetworkMessage message = new NetworkMessage(
            MessageType.CHAT_MESSAGE,
            matchId,
            phaseId,
            0,
            String.valueOf(chat.getId()),
            chat.getSenderName(),
            chat.getChannel().name(),
            chat.getContent(),
            chat.getSentAt().toString()
        );

        for (ClientHandler client : server.snapshotClients()) {
            Player recipient = client.getPlayer();
            if (recipient == null) {
                continue;
            }
            if (room.findPlayerById(recipient.getId()) == null) {
                continue;
            }
            if (chatService.canRead(recipient, chat.getChannel())) {
                client.send(message);
            }
        }
    }

    void addSystemLog(Room room, String content) {
        ChatMessage message = chatService.addSystemLog(content);
        if (message != null && room != null) {
            broadcastChatToAuthorizedPlayers(room, message);
        }
    }

    /** Mengirim snapshot vote siang secara realtime ("voterId,targetId,locked") ke seluruh pemain di room. */
    void broadcastVoteSnapshot(Room room) {
        if (room == null) {
            return;
        }
        GameState state = gameEngine.getState();
        if (state == null || state.getDayVotingState() == null || state.getGamePhase() != GamePhase.DAY_VOTING) {
            return;
        }
        ArrayList<VoteRecord> votes = new ArrayList<>(state.getDayVotingState().getVotes());
        String[] fields = new String[votes.size()];
        for (int i = 0; i < votes.size(); i++) {
            VoteRecord vote = votes.get(i);
            fields[i] = vote.getVoterId() + "," + vote.getTargetId() + "," + vote.isLocked();
        }
        server.broadcastToRoom(room, new NetworkMessage(
            MessageType.VOTE_UPDATE,
            state.getMatchId(),
            state.getPhaseId(),
            0,
            fields
        ));
    }

    void sendRoomSnapshot(Room room) {
        if (room == null) {
            return;
        }

        GameState state = gameEngine.getState();
        int matchId = state == null ? 0 : state.getMatchId();
        int phaseId = state == null ? 0 : state.getPhaseId();
        ArrayList<Player> roomPlayers = room.getPlayers();

        for (ClientHandler client : server.snapshotClients()) {
            Player recipient = client.getPlayer();
            if (recipient == null || room.findPlayerById(recipient.getId()) == null) {
                continue;
            }

            client.send(new NetworkMessage(
                MessageType.ROOM_UPDATED,
                matchId,
                phaseId,
                0,
                room.getRoomCode(),
                room.getStatus().name(),
                String.valueOf(room.getPlayerCount()),
                String.valueOf(room.getMaxPlayers())
            ));

            for (Player target : roomPlayers) {
                String roleName = visibleRoleName(recipient, target);
                client.send(new NetworkMessage(
                    MessageType.PLAYER_INFO,
                    matchId,
                    phaseId,
                    0,
                    String.valueOf(target.getId()),
                    target.getDisplayName(),
                    target.getConnectionStatus().name(),
                    String.valueOf(target.isAlive()),
                    String.valueOf(target.isHost()),
                    roleName,
                    String.valueOf(target.getAvatarIndex()),
                    target.getAccount() == null ? target.getDisplayName() : target.getAccount().getUsername()
                ));
            }
        }
    }

    private String visibleRoleName(Player recipient, Player target) {
        if (target.getRole() == null) {
            return "UNASSIGNED";
        }
        if (target.getId() == recipient.getId() || !target.isAlive()) {
            return target.getRole().getRoleType().name();
        }
        return "UNKNOWN";
    }

    // Callback dari GameEngine.

    @Override
    public void onRolesAssigned(GameState state) {
        if (state == null) {
            return;
        }

        // Role hanya dikirim kepada pemilik role tersebut.
        for (Player player : state.getPlayers()) {
            Role role = player.getRole();
            if (role != null) {
                server.sendPrivate(player.getId(), new NetworkMessage(
                    MessageType.ROLE_ASSIGNED,
                    state.getMatchId(),
                    state.getPhaseId(),
                    0,
                    role.getRoleType().name(),
                    role.getFaction().name()
                ));
            }
        }
    }

    @Override
    public void onPhaseChanged(
            GamePhase phase,
            int roundNumber,
            int phaseId,
            int durationSeconds
    ) {
        GameState state = gameEngine.getState();
        if (state == null) {
            return;
        }

        Room room = findMatchRoom();
        if (room == null) {
            return;
        }

        server.broadcastToRoom(room, new NetworkMessage(
            MessageType.PHASE_CHANGED,
            state.getMatchId(),
            phaseId,
            0,
            phase.name(),
            String.valueOf(roundNumber),
            String.valueOf(durationSeconds)
        ));
    }

    @Override
    public void onEliminationsResolved(GamePhase phase, ArrayList<DeathEvent> events) {
        GameState state = gameEngine.getState();
        Room room = findMatchRoom();
        if (state == null || room == null) {
            return;
        }

        for (DeathEvent event : events) {
            // Serangan yang diblokir Guardian tidak diumumkan agar target tetap rahasia.
            if (event.isBlocked()) {
                continue;
            }

            Player target = state.findPlayerById(event.getTargetId());
            if (target == null) {
                continue;
            }

            String roleName = (!target.isAlive() && target.getRole() != null)
                    ? target.getRole().getRoleType().name()
                    : "UNKNOWN";

            server.broadcastToRoom(room, new NetworkMessage(
                MessageType.PLAYER_ELIMINATED,
                state.getMatchId(),
                state.getPhaseId(),
                0,
                String.valueOf(target.getId()),
                event.getCause().name(),
                "false",
                roleName
            ));
        }

        sendRoomSnapshot(room);
    }

    @Override
    public void onSeerInspection(int seerId, String targetName, RoleType detectedRole) {
        GameState state = gameEngine.getState();
        int matchId = state == null ? 0 : state.getMatchId();
        int phaseId = state == null ? 0 : state.getPhaseId();
        String roleCode = detectedRole == null ? "UNKNOWN" : detectedRole.name();
        String fallback = "Role " + targetName + ": " + roleCode + ".";
        server.sendPrivate(seerId, new NetworkMessage(
            MessageType.PRIVATE_NOTICE,
            matchId,
            phaseId,
            0,
            fallback,
            targetName,
            roleCode
        ));
    }

    @Override
    public void onPrivateNotice(int playerId, String message) {
        server.sendPrivate(playerId, message);
    }

    @Override
    public void onMatchFinished(MatchResult result) {
        Room room = findMatchRoom();
        if (room == null || result == null) {
            return;
        }

        GameState state = gameEngine.getState();
        if (state != null) {
            for (Player player : state.getPlayers()) {
                Role role = player.getRole();
                if (role == null) {
                    continue;
                }

                server.broadcastToRoom(room, new NetworkMessage(
                    MessageType.ROLE_REVEAL,
                    result.getMatchId(),
                    state.getPhaseId(),
                    0,
                    String.valueOf(player.getId()),
                    player.getDisplayName(),
                    role.getRoleType().name(),
                    role.getFaction().name()
                ));
            }
        }

        String winner = result.getWinner() == null ? "NONE" : result.getWinner().name();
        server.broadcastToRoom(room, new NetworkMessage(
            MessageType.MATCH_FINISHED,
            result.getMatchId(),
            state == null ? 0 : state.getPhaseId(),
            0,
            winner,
            result.getOutcome().name(),
            String.valueOf(result.getTotalRounds()),
            result.getStartedAt() == null ? "" : result.getStartedAt().toString(),
            result.getFinishedAt() == null ? "" : result.getFinishedAt().toString()
        ));

        roomService.finishMatchRoom(room);
        sendRoomSnapshot(room);
    }

    private Room findMatchRoom() {
        ArrayList<Room> allRooms = roomService.getRooms();
        for (Room room : allRooms) {
            if (room.getStatus() == RoomStatus.PLAYING) {
                return room;
            }
        }
        return null;
    }
}
