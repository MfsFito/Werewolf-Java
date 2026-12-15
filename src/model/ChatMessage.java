// TIO

package model;

import java.time.LocalDateTime;
import model.enums.ChatChannel;

public class ChatMessage {

    private final int id;
    private final int senderPlayerId;
    private final String senderName;
    private final ChatChannel channel;
    private final String content;
    private final LocalDateTime sentAt;

    public ChatMessage(
            int id,
            int senderPlayerId,
            String senderName,
            ChatChannel channel,
            String content
    ) {
        this.id = id;
        this.senderPlayerId = senderPlayerId;
        this.senderName = senderName;
        this.channel = channel;
        this.content = content;
        this.sentAt = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public int getSenderPlayerId() {
        return senderPlayerId;
    }

    public String getSenderName() {
        return senderName;
    }

    public ChatChannel getChannel() {
        return channel;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}