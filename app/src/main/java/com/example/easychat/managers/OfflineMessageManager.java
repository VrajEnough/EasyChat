package com.example.easychat.managers;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.easychat.models.ChatMessage;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OfflineMessageManager {
    private static final String OFFLINE_MESSAGES_KEY = "offline_messages";
    private SharedPreferences preferences;
    private Gson gson;

    public OfflineMessageManager(Context context) {
        preferences = context.getSharedPreferences(OFFLINE_MESSAGES_KEY, Context.MODE_PRIVATE);
        gson = new Gson();
    }

    public void saveOfflineMessage(ChatMessage message, String conversationId) {
        String key = "msg_" + System.currentTimeMillis();
        OfflineMessage offlineMessage = new OfflineMessage(message, conversationId);
        String json = gson.toJson(offlineMessage);
        preferences.edit().putString(key, json).apply();
    }

    public List<OfflineMessage> getOfflineMessages() {
        List<OfflineMessage> messages = new ArrayList<>();
        Map<String, ?> allEntries = preferences.getAll();

        for (Map.Entry<String, ?> entry : allEntries.entrySet()) {
            try {
                OfflineMessage message = gson.fromJson((String) entry.getValue(),
                        OfflineMessage.class);
                messages.add(message);
            } catch (Exception e) {
                // Remove corrupted entry
                preferences.edit().remove(entry.getKey()).apply();
            }
        }

        return messages;
    }

    public void removeOfflineMessage(String messageId) {
        preferences.edit().remove(messageId).apply();
    }

    public void retryOfflineMessages() {
        List<OfflineMessage> messages = getOfflineMessages();

        for (OfflineMessage offlineMessage : messages) {
            // Retry sending each message
            retryMessage(offlineMessage);
        }
    }

    private void retryMessage(OfflineMessage offlineMessage) {
        DatabaseReference messagesRef = FirebaseDatabase.getInstance()
                .getReference("conversations")
                .child(offlineMessage.getConversationId())
                .child("messages");

        messagesRef.push().setValue(offlineMessage.getMessage())
                .addOnSuccessListener(aVoid -> {
                    removeOfflineMessage(offlineMessage.getMessage().getMessageId());
                })
                .addOnFailureListener(e -> {
                    // Keep in offline storage for next retry
                });
    }

    static class OfflineMessage {
        private ChatMessage message;
        private String conversationId;

        public OfflineMessage(ChatMessage message, String conversationId) {
            this.message = message;
            this.conversationId = conversationId;
        }

        // Getters and setters
        public ChatMessage getMessage() { return message; }
        public void setMessage(ChatMessage message) { this.message = message; }

        public String getConversationId() { return conversationId; }
        public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    }
}

