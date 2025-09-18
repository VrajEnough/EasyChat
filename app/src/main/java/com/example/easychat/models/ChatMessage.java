package com.example.easychat.models;

import java.util.HashMap;
import java.util.Map;

public class ChatMessage {
    private String messageId;
    private String text;
    private String senderId;
    private String senderName;
    private long timestamp;
    private Map<String, Long> seenBy;
    private String attachmentUrl;
    private String attachmentType;

    public ChatMessage() {}

    public ChatMessage(String text, String senderId, String senderName) {
        this.text = text;
        this.senderId = senderId;
        this.senderName = senderName;
        this.timestamp = System.currentTimeMillis();
        this.seenBy = new HashMap<>();
    }

    // Getters and setters
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public Map<String, Long> getSeenBy() { return seenBy; }
    public void setSeenBy(Map<String, Long> seenBy) { this.seenBy = seenBy; }

    public String getAttachmentUrl() { return attachmentUrl; }
    public void setAttachmentUrl(String attachmentUrl) { this.attachmentUrl = attachmentUrl; }

    public String getAttachmentType() { return attachmentType; }
    public void setAttachmentType(String attachmentType) { this.attachmentType = attachmentType; }
}
