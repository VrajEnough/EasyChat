package com.example.easychat.models;

import java.util.List;

public class Conversation {
    private String conversationId;
    private List<String> participants;
    private String type; // "1-to-1", "group", "broadcast"
    private long createdAt;
    private String lastMessage;
    private long lastMessageTime;
    private String createdBy;

    public Conversation() {}

    public Conversation(List<String> participants, String type, String createdBy) {
        this.participants = participants;
        this.type = type;
        this.createdBy = createdBy;
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and setters
    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public List<String> getParticipants() { return participants; }
    public void setParticipants(List<String> participants) { this.participants = participants; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public long getLastMessageTime() { return lastMessageTime; }
    public void setLastMessageTime(long lastMessageTime) { this.lastMessageTime = lastMessageTime; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
