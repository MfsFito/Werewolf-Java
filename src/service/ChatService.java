// TIO

package service;

import java.util.ArrayList;

import model.ChatMessage;
import model.Player;
import model.enums.ChatChannel;
import model.enums.GamePhase;
import model.enums.RoleType;

public class ChatService {

    private final ArrayList<ChatMessage> messages;

    private int nextMessageId;

    public ChatService() {
        messages = new ArrayList<>();
        nextMessageId = 0;
    }

    public synchronized ChatMessage sendMessage(
            Player sender,
            ChatChannel channel,
            String content,
            GamePhase phase
    ) {
        if (!canWrite(sender, channel, phase)) {
            return null;
        }

        if (content == null || content.trim().isEmpty()) {
            return null;
        }

        String cleanContent = content.trim();

        if (cleanContent.length() > 500) {
            return null;
        }

        ChatMessage message = new ChatMessage(
            ++nextMessageId,
            sender.getId(),
            sender.getDisplayName(),
            channel,
            cleanContent
        );

        messages.add(message);

        return message;
    }

    public synchronized boolean canRead(
            Player player,
            ChatChannel channel
    ) {
        if (player == null || channel == null) {
            return false;
        }

        switch (channel) {
            case LOBBY:
            case PUBLIC:
            case SYSTEM_LOG:
                return true;

            case WEREWOLF:
                return player.isAlive()
                    && player.getRole() != null
                    && player.getRole().getRoleType() == RoleType.WEREWOLF;

            case GHOST:
                return !player.isAlive();

            default:
                return false;
        }
    }

    public synchronized boolean canWrite(
            Player player,
            ChatChannel channel,
            GamePhase phase
    ) {
        if (player == null || channel == null || phase == null) {
            return false;
        }

        switch (channel) {
            case LOBBY:
                return player.isConnected() && phase == GamePhase.LOBBY;

            case PUBLIC:
                return player.isAlive()
                    && phase == GamePhase.DAY_DISCUSSION;

            case WEREWOLF:
                return player.isAlive()
                    && player.getRole() != null
                    && player.getRole().getRoleType() == RoleType.WEREWOLF
                    && phase == GamePhase.NIGHT;

            case GHOST:
                return !player.isAlive()
                    && phase != GamePhase.LOBBY
                    && phase != GamePhase.FINISHED;

            case SYSTEM_LOG:
                return false;

            default:
                return false;
        }
    }

    public synchronized ChatMessage addSystemLog(String content) {
        if (content == null || content.trim().isEmpty()) {
            return null;
        }

        ChatMessage message = new ChatMessage(
            ++nextMessageId,
            0,
            "SYSTEM",
            ChatChannel.SYSTEM_LOG,
            content.trim()
        );

        messages.add(message);

        return message;
    }

    public synchronized ArrayList<ChatMessage> getMessagesFor(
            Player player,
            ChatChannel channel
    ) {
        ArrayList<ChatMessage> result = new ArrayList<>();

        if (!canRead(player, channel)) {
            return result;
        }

        for (ChatMessage message : messages) {
            if (message.getChannel() == channel) {
                result.add(message);
            }
        }

        return result;
    }

    public synchronized ArrayList<ChatMessage> getAllMessages() {
        return new ArrayList<>(messages);
    }

    public synchronized void clear() {
        messages.clear();
        nextMessageId = 0;
    }
}