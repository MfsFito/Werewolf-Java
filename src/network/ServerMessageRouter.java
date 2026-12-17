
package network;

import java.util.Locale;
import model.ChatMessage;
import model.GameState;
import model.NightAction;
import model.Player;
import model.PlayerAccount;
import model.PlayerProfile;
import model.Room;
import model.VoteRecord;
import model.enums.ActionType;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import model.enums.RoomStatus;
import model.enums.VoteType;
import service.AccountService;
import service.ChatService;
import service.GameEngine;
import service.PlayerProfileService;
import service.RoomService;


class ServerMessageRouter {

    private final GameServer server;
    private final AccountService accountService;
    private final RoomService roomService;
    private final GameEngine gameEngine;
    private final ChatService chatService;
    private final ServerGameBroadcaster broadcaster;
    private final PlayerProfileService profileService;

    ServerMessageRouter(
            GameServer server,
            AccountService accountService,
            RoomService roomService,
            GameEngine gameEngine,
            ChatService chatService,
            ServerGameBroadcaster broadcaster,
            PlayerProfileService profileService
    ) {
        this.server = server;
        this.accountService = accountService;
        this.roomService = roomService;
        this.gameEngine = gameEngine;
        this.chatService = chatService;
        this.broadcaster = broadcaster;
        this.profileService = profileService;
    }

    void route(ClientHandler handler, NetworkMessage message) {
        if (handler == null || message == null) {
            return;
        }

        MessageType type = message.getType();
        try {
            // Autentikasi adalah satu-satunya operasi sebelum login.
            if (type == MessageType.AUTH_LOGIN) {
                handleLogin(handler, message);
                return;
            }
            if (type == MessageType.AUTH_REGISTER) {
                handleRegister(handler, message);
                return;
            }

            Player player = handler.getPlayer();
            if (player == null) {
                server.sendError(handler, message.getRequestId(), "Silakan login terlebih dahulu.");
                return;
            }

            switch (type) {
                case PROFILE_REQUEST:
                    handleProfileRequest(handler, message);
                    break;
                case PROFILE_AVATAR_UPDATE:
                    handleAvatarUpdate(handler, message);
                    break;
                case CREATE_ROOM:
                    handleCreateRoom(handler, message);
                    break;
                case JOIN_ROOM:
                    handleJoinRoom(handler, message);
                    break;
                case LEAVE_ROOM:
                    handleLeaveRoom(handler, message);
                    break;
                case REMOVE_PLAYER:
                    handleRemovePlayer(handler, message);
                    break;
                case START_MATCH:
                    handleStartMatch(handler, message);
                    break;
                case NIGHT_ACTION:
                    handleNightAction(handler, message);
                    break;
                case DAY_VOTE:
                    handleDayVote(handler, message);
                    break;
                case CHAT_SEND:
                    handleChat(handler, message);
                    break;
                default:
                    server.sendError(handler, message.getRequestId(), "Jenis permintaan tidak dikenal.");
                    break;
            }
        } catch (Exception e) {
            server.sendError(handler, message.getRequestId(), "Permintaan gagal diproses.");
            System.err.println("Server error: " + e.getMessage());
        }
    }

    private void handleLogin(ClientHandler handler, NetworkMessage message) {
        if (handler.isAuthenticated()) {
            server.sendError(handler, message.getRequestId(), "Anda sudah login.");
            return;
        }

        String username = message.getField(0);
        String password = message.getField(1);
        if (username == null || password == null) {
            server.sendError(handler, message.getRequestId(), "Data login tidak lengkap.");
            return;
        }

        PlayerAccount account = accountService.authenticate(username, password);
        if (account == null) {
            handler.send(new NetworkMessage(
                MessageType.AUTH_FAILED,
                0, 0, message.getRequestId(),
                "Username atau password salah."
            ));
            return;
        }

        authenticatePlayer(handler, account, message.getRequestId());
    }

    private void handleRegister(ClientHandler handler, NetworkMessage message) {
        if (handler.isAuthenticated()) {
            server.sendError(handler, message.getRequestId(), "Anda sudah login.");
            return;
        }

        String username = message.getField(0);
        String password = message.getField(1);
        String displayName = message.getField(2);
        if (username == null || password == null || displayName == null) {
            server.sendError(handler, message.getRequestId(), "Data registrasi tidak lengkap.");
            return;
        }

        PlayerAccount account = accountService.register(username, password, displayName);
        if (account == null) {
            handler.send(new NetworkMessage(
                MessageType.AUTH_FAILED,
                0, 0, message.getRequestId(),
                "Registrasi gagal. Periksa username."
            ));
            return;
        }

        authenticatePlayer(handler, account, message.getRequestId());
    }

    private void authenticatePlayer(ClientHandler handler, PlayerAccount account, int requestId) {
        String displayName = account.getDisplayName();
        Player player = server.tryRegisterAuthenticatedPlayer(handler, account, displayName);
        if (player == null) {
            handler.send(new NetworkMessage(
                MessageType.AUTH_FAILED,
                0, 0, requestId,
                "Akun ini sedang digunakan pada perangkat lain."
            ));
            return;
        }

        PlayerProfile profile = profileService.getProfile(account.getId());
        if (profile != null) {
            player.setAvatarIndex(profile.getAvatarIndex());
        }

        handler.send(new NetworkMessage(
            MessageType.AUTH_OK,
            0, 0, requestId,
            String.valueOf(player.getId()),
            player.getDisplayName(),
            String.valueOf(player.getAvatarIndex())
        ));
    }

    private void handleProfileRequest(ClientHandler handler, NetworkMessage message) {
        Player requester = handler.getPlayer();
        int targetPlayerId = parseOptionalInt(message.getField(0), 0);
        Player target = requester;

        if (targetPlayerId > 0 && targetPlayerId != requester.getId()) {
            Room requesterRoom = roomService.getRoomForPlayer(requester.getId());
            if (requesterRoom == null) {
                server.sendError(handler, message.getRequestId(), "Profil pemain lain hanya dapat dilihat dari room yang sama.");
                return;
            }
            target = requesterRoom.findPlayerById(targetPlayerId);
            if (target == null) {
                server.sendError(handler, message.getRequestId(), "Pemain tidak ditemukan dalam room.");
                return;
            }
        }

        if (target.getAccount() == null) {
            server.sendError(handler, message.getRequestId(), "Data akun pemain tidak tersedia.");
            return;
        }

        PlayerProfile profile = profileService.getProfile(target.getAccount().getId());
        if (profile == null) {
            server.sendError(handler, message.getRequestId(), "Data profil belum tersedia. Periksa tabel profil database.");
            return;
        }

        sendProfileResponse(handler, message.getRequestId(), profile);
    }

    private void handleAvatarUpdate(ClientHandler handler, NetworkMessage message) {
        Player player = handler.getPlayer();
        int avatarIndex = parseOptionalInt(message.getField(0), -1);
        if (avatarIndex < 1 || avatarIndex > 12) {
            server.sendError(handler, message.getRequestId(), "Pilihan avatar tidak valid.");
            return;
        }
        if (player.getAccount() == null || !profileService.changeAvatar(player.getAccount().getId(), avatarIndex)) {
            handler.send(new NetworkMessage(
                MessageType.PROFILE_AVATAR_UPDATED,
                0, 0, message.getRequestId(),
                "false", String.valueOf(player.getAvatarIndex()),
                "Avatar gagal disimpan. Periksa koneksi database."
            ));
            return;
        }

        player.setAvatarIndex(avatarIndex);
        handler.send(new NetworkMessage(
            MessageType.PROFILE_AVATAR_UPDATED,
            0, 0, message.getRequestId(),
            "true", String.valueOf(avatarIndex), "Avatar berhasil diperbarui."
        ));

        Room room = roomService.getRoomForPlayer(player.getId());
        if (room != null) {
            broadcaster.sendRoomSnapshot(room);
        }
    }

    private void sendProfileResponse(ClientHandler handler, int requestId, PlayerProfile profile) {
        handler.send(new NetworkMessage(
            MessageType.PROFILE_RESPONSE,
            0, 0, requestId,
            String.valueOf(profile.getAccountId()),
            profile.getUsername(),
            profile.getDisplayName(),
            profile.getStatus().name(),
            String.valueOf(profile.getAvatarIndex()),
            String.valueOf(profile.getTotalMatches()),
            String.valueOf(profile.getWins()),
            String.valueOf(profile.getDraws()),
            String.valueOf(profile.getLosses()),
            String.valueOf(profile.getHeroWins()),
            String.valueOf(profile.getVillainWins()),
            profile.getMostPlayedRole(),
            String.valueOf(profile.getMostPlayedRoleCount())
        ));
    }

    private void handleCreateRoom(ClientHandler handler, NetworkMessage message) {
        Player player = handler.getPlayer();
        Room room = roomService.createRoom(player);
        if (room == null) {
            server.sendError(handler, message.getRequestId(), "Room tidak dapat dibuat.");
            return;
        }

        handler.send(new NetworkMessage(
            MessageType.ROOM_CREATED,
            0, 0, message.getRequestId(),
            room.getRoomCode(),
            room.getStatus().name(),
            String.valueOf(room.getMaxPlayers())
        ));

        broadcaster.addSystemLog(room, player.getDisplayName() + " membuat room.");
        broadcaster.sendRoomSnapshot(room);
    }

    private void handleJoinRoom(ClientHandler handler, NetworkMessage message) {
        Player player = handler.getPlayer();
        String roomCode = message.getField(0);
        Room room = roomService.joinRoom(roomCode, player);
        if (room == null) {
            server.sendError(handler, message.getRequestId(), "Room tidak ditemukan atau sudah penuh.");
            return;
        }

        handler.send(new NetworkMessage(
            MessageType.ROOM_JOINED,
            0, 0, message.getRequestId(),
            room.getRoomCode(),
            room.getStatus().name(),
            String.valueOf(room.getMaxPlayers())
        ));

        broadcaster.addSystemLog(room, player.getDisplayName() + " bergabung ke room.");
        broadcaster.sendRoomSnapshot(room);
    }

    private void handleLeaveRoom(ClientHandler handler, NetworkMessage message) {
        Player player = handler.getPlayer();
        Room room = roomService.getRoomForPlayer(player.getId());
        if (room == null || room.getStatus() != RoomStatus.WAITING) {
            server.sendError(handler, message.getRequestId(), "Room tidak dapat ditinggalkan saat ini.");
            return;
        }

        if (room.isHost(player)) {
            broadcaster.addSystemLog(room, player.getDisplayName() + " menutup room.");
            server.broadcastToRoom(room, new NetworkMessage(
                MessageType.ROOM_CLOSED,
                0, 0, message.getRequestId(),
                "Host menutup room. Kembali ke menu utama."
            ));
            roomService.leaveRoom(player);
        } else {
            broadcaster.addSystemLog(room, player.getDisplayName() + " meninggalkan room.");
            roomService.leaveRoom(player);
            handler.send(new NetworkMessage(
                MessageType.ROOM_LEFT,
                0, 0, message.getRequestId(),
                "Kamu telah meninggalkan room."
            ));
            broadcaster.sendRoomSnapshot(room);
        }
    }

    private void handleRemovePlayer(ClientHandler handler, NetworkMessage message) {
        Player host = handler.getPlayer();
        int targetId = parsePositiveInt(message.getField(0));
        if (targetId <= 0) {
            server.sendError(handler, message.getRequestId(), "Target pemain tidak valid.");
            return;
        }

        Room room = roomService.getRoomForPlayer(host.getId());
        if (room == null) {
            server.sendError(handler, message.getRequestId(), "Anda tidak berada dalam room.");
            return;
        }

        Player targetPlayer = room.findPlayerById(targetId);
        if (targetPlayer == null) {
            server.sendError(handler, message.getRequestId(), "Pemain tidak ditemukan dalam room.");
            return;
        }
        String targetName = targetPlayer.getDisplayName();

        if (!roomService.removePlayer(host, targetId)) {
            server.sendError(handler, message.getRequestId(), "Anda tidak memiliki izin mengeluarkan pemain.");
            return;
        }

        ClientHandler targetHandler = server.findHandler(targetId);
        if (targetHandler != null) {
            targetHandler.send(new NetworkMessage(
                MessageType.PLAYER_REMOVED,
                0, 0, message.getRequestId(),
                "Anda dikeluarkan dari room."
            ));
        }

        broadcaster.addSystemLog(room, targetName + " dikeluarkan dari room oleh Host.");
        broadcaster.sendRoomSnapshot(room);
    }

    private void handleStartMatch(ClientHandler handler, NetworkMessage message) {
        Player host = handler.getPlayer();
        Room room = roomService.getRoomForPlayer(host.getId());
        if (room == null || !room.isHost(host)) {
            server.sendError(handler, message.getRequestId(), "Hanya Host yang dapat memulai pertandingan.");
            return;
        }

        if (!roomService.markPlaying(host)) {
            server.sendError(handler, message.getRequestId(), "Minimal 6 pemain terhubung diperlukan.");
            return;
        }

        chatService.clear();

        gameEngine.startMatch(room);
        GameState state = gameEngine.getState();
        if (state == null) {
            room.resetToWaiting();
            server.sendError(handler, message.getRequestId(), "Game gagal dimulai.");
            return;
        }

        broadcaster.addSystemLog(room, "Pertandingan dimulai.");
        broadcaster.sendRoomSnapshot(room);
    }

    private void handleNightAction(ClientHandler handler, NetworkMessage message) {
        GameState state = gameEngine.getState();
        if (state == null || message.getMatchId() != state.getMatchId()) {
            server.sendError(handler, message.getRequestId(), "Pertandingan tidak ditemukan.");
            return;
        }
        if (message.getPhaseId() != state.getPhaseId()) {
            server.sendError(handler, message.getRequestId(), "Permintaan berasal dari fase yang sudah berakhir.");
            return;
        }

        String actionName = message.getField(0);
        int targetId = parsePositiveInt(message.getField(1));
        if (actionName == null || targetId <= 0) {
            server.sendError(handler, message.getRequestId(), "Data aksi malam tidak valid.");
            return;
        }

        ActionType actionType;
        try {
            actionType = ActionType.valueOf(actionName);
        } catch (IllegalArgumentException e) {
            server.sendError(handler, message.getRequestId(), "Jenis aksi tidak dikenal.");
            return;
        }

        Player actor = handler.getPlayer();
        NightAction action = new NightAction(
            message.getRequestId(),
            actor.getId(),
            targetId,
            actionType,
            state.getRoundNumber(),
            message.getPhaseId()
        );

        boolean accepted = gameEngine.submitNightAction(action);
        handler.send(new NetworkMessage(
            MessageType.ACTION_RESULT,
            state.getMatchId(),
            state.getPhaseId(),
            message.getRequestId(),
            String.valueOf(accepted),
            accepted ? "Aksi diterima." : "Aksi ditolak."
        ));
    }

    private void handleDayVote(ClientHandler handler, NetworkMessage message) {
        GameState state = gameEngine.getState();
        if (state == null || message.getMatchId() != state.getMatchId()) {
            server.sendError(handler, message.getRequestId(), "Pertandingan tidak ditemukan.");
            return;
        }
        if (message.getPhaseId() != state.getPhaseId()) {
            server.sendError(handler, message.getRequestId(), "Permintaan berasal dari fase yang sudah berakhir.");
            return;
        }

        int targetId = parsePositiveInt(message.getField(0));
        if (targetId <= 0) {
            server.sendError(handler, message.getRequestId(), "Target voting tidak valid.");
            return;
        }

        Player voter = handler.getPlayer();
        VoteRecord vote = new VoteRecord(voter.getId(), targetId, VoteType.DAY_LYNCH);
        boolean accepted = gameEngine.submitDayVote(vote, message.getPhaseId(), message.getRequestId());

        handler.send(new NetworkMessage(
            MessageType.VOTE_RESULT,
            state.getMatchId(),
            state.getPhaseId(),
            message.getRequestId(),
            String.valueOf(accepted),
            accepted ? "Vote diterima." : "Vote ditolak."
        ));

        if (accepted) {
            Room room = roomService.getRoomForPlayer(voter.getId());
            if (room != null) {
                Player target = state.findPlayerById(targetId);
                String targetName = target == null ? ("Pemain #" + targetId) : target.getDisplayName();
                VoteRecord recorded = state.getDayVotingState().findVoteByVoter(voter.getId());
                boolean locked = recorded != null && recorded.isLocked();
                String actionText = locked
                    ? voter.getDisplayName() + " mengunci suara untuk " + targetName + "."
                    : voter.getDisplayName() + " memilih " + targetName + ".";
                broadcaster.broadcastVoteSnapshot(room);
                broadcaster.addSystemLog(room, actionText);
            }
        }
    }

    private void handleChat(ClientHandler handler, NetworkMessage message) {
        Player sender = handler.getPlayer();
        Room room = roomService.getRoomForPlayer(sender.getId());
        if (room == null) {
            server.sendError(handler, message.getRequestId(), "Anda tidak berada dalam room.");
            return;
        }

        String channelName = message.getField(0);
        String content = message.getField(1);
        if (channelName == null || content == null) {
            server.sendError(handler, message.getRequestId(), "Data chat tidak lengkap.");
            return;
        }

        ChatChannel channel;
        try {
            channel = ChatChannel.valueOf(channelName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            server.sendError(handler, message.getRequestId(), "Kanal chat tidak dikenal.");
            return;
        }

        GameState state = gameEngine.getState();
        if (room.getStatus() == RoomStatus.PLAYING && state != null && !state.isFinished()) {
            if (message.getMatchId() != state.getMatchId() || message.getPhaseId() != state.getPhaseId()) {
                server.sendError(handler, message.getRequestId(), "Pesan chat berasal dari fase yang sudah berakhir.");
                return;
            }
        }

        GamePhase phase = (room.getStatus() != RoomStatus.PLAYING || state == null)
            ? GamePhase.LOBBY
            : state.getGamePhase();
        ChatMessage chat = chatService.sendMessage(sender, channel, content, phase);
        if (chat == null) {
            server.sendError(handler, message.getRequestId(), "Anda tidak memiliki izin mengirim pesan.");
            return;
        }

        broadcaster.broadcastChatToAuthorizedPlayers(room, chat);
    }

    private static int parseOptionalInt(String raw, int fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parsePositiveInt(String raw) {
        if (raw == null) {
            return -1;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
