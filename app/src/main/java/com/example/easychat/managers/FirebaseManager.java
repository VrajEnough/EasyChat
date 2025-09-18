package com.example.easychat.managers;

import android.net.Uri;

import com.example.easychat.models.ChatMessage;
import com.example.easychat.models.Conversation;
import com.example.easychat.models.User;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.OnProgressListener;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseManager {
    private static FirebaseManager instance;
    private FirebaseAuth auth;
    private FirebaseDatabase database;
    private FirebaseStorage storage;
    private DatabaseReference usersRef;
    private DatabaseReference conversationsRef;
    private DatabaseReference presenceRef;

    private String currentUserId;
    private User currentUser;

    private FirebaseManager() {
        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        storage = FirebaseStorage.getInstance();

        usersRef = database.getReference("users");
        conversationsRef = database.getReference("conversations");
        presenceRef = database.getReference("presence");

        if (auth.getCurrentUser() != null) {
            currentUserId = auth.getCurrentUser().getUid();
            setupPresence();
        }
    }

    public static synchronized FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }

    // Authentication Methods
    public void loginUser(String email, String password, OnCompleteListener<AuthResult> listener) {
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(listener);
    }

    public void registerUser(String email, String password, String name, OnCompleteListener<AuthResult> listener) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && auth.getCurrentUser() != null) {
                        currentUserId = auth.getCurrentUser().getUid();

                        // Create user profile in database
                        User newUser = new User(currentUserId, name, email);
                        usersRef.child(currentUserId).setValue(newUser)
                                .addOnCompleteListener(profileTask -> {
                                    if (profileTask.isSuccessful()) {
                                        setupPresence();
                                    }
                                    listener.onComplete(task);
                                });
                    } else {
                        listener.onComplete(task);
                    }
                });
    }

    public void logoutUser() {
        if (currentUserId != null) {
            // Set user offline before logging out
            presenceRef.child(currentUserId).child("online").setValue(false);
            presenceRef.child(currentUserId).child("lastActive").setValue(System.currentTimeMillis());
        }
        auth.signOut();
        currentUserId = null;
        currentUser = null;
    }

    // User Management
    public void getCurrentUser(ValueEventListener listener) {
        if (currentUserId != null) {
            usersRef.child(currentUserId).addValueEventListener(listener);
        }
    }

    public void getAllUsers(ValueEventListener listener) {
        usersRef.addValueEventListener(listener);
    }

    public void getUserById(String userId, ValueEventListener listener) {
        usersRef.child(userId).addListenerForSingleValueEvent(listener);
    }

    // Conversation Management
    public void createConversation(List<String> participantIds, String type,
                                   OnCompleteListener<Void> listener) {
        DatabaseReference newConversationRef = conversationsRef.push();
        String conversationId = newConversationRef.getKey();

        Conversation conversation = new Conversation(participantIds, type, currentUserId);
        conversation.setConversationId(conversationId);

        newConversationRef.child("meta").setValue(conversation)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        for (String participantId : participantIds) {
                            database.getReference("user-conversations")
                                    .child(participantId)
                                    .child(conversationId)
                                    .child("lastSeen")
                                    .setValue(System.currentTimeMillis());
                        }
                    }
                    listener.onComplete(task);  // ✅ Now Task<Void>
                });
    }


    public void getUserConversations(ValueEventListener listener) {
        if (currentUserId != null) {
            database.getReference("user-conversations")
                    .child(currentUserId)
                    .addValueEventListener(listener);
        }
    }

    public void getConversation(String conversationId, ValueEventListener listener) {
        conversationsRef.child(conversationId).child("meta").addValueEventListener(listener);
    }

    // Message Management
    public void sendMessage(String conversationId, ChatMessage message,
                            OnCompleteListener<Void> listener) {
        DatabaseReference messageRef = conversationsRef.child(conversationId)
                .child("messages")
                .push();

        message.setMessageId(messageRef.getKey());
        message.setTimestamp(System.currentTimeMillis());

        messageRef.setValue(message).addOnCompleteListener(listener);

        // Update conversation last message
        Map<String, Object> updates = new HashMap<>();
        updates.put("lastMessage", message.getText());
        updates.put("lastMessageTime", message.getTimestamp());

        conversationsRef.child(conversationId).child("meta").updateChildren(updates);
    }

    public void markMessageAsSeen(String conversationId, String messageId) {
        if (currentUserId != null) {
            conversationsRef.child(conversationId)
                    .child("messages")
                    .child(messageId)
                    .child("seenBy")
                    .child(currentUserId)
                    .setValue(System.currentTimeMillis());
        }
    }

    // Presence Management
    private void setupPresence() {
        if (currentUserId != null) {
            DatabaseReference userPresenceRef = presenceRef.child(currentUserId);

            // Set user online
            userPresenceRef.child("online").setValue(true);
            userPresenceRef.child("lastActive").setValue(System.currentTimeMillis());

            // Set up disconnect handlers
            userPresenceRef.child("online").onDisconnect().setValue(false);
            userPresenceRef.child("lastActive").onDisconnect().setValue(System.currentTimeMillis());
        }
    }

    public void updateTypingStatus(String conversationId, boolean isTyping) {
        if (currentUserId != null) {
            DatabaseReference typingRef = database.getReference("typing")
                    .child(conversationId)
                    .child(currentUserId);

            if (isTyping) {
                typingRef.setValue(System.currentTimeMillis());
            } else {
                typingRef.removeValue();
            }
        }
    }

    // File Upload
    public void uploadFile(Uri fileUri, String conversationId, String fileType,
                           OnSuccessListener<UploadTask.TaskSnapshot> successListener,
                           OnFailureListener failureListener,
                           OnProgressListener<UploadTask.TaskSnapshot> progressListener) {

        String fileName = fileType + "s/" + currentUserId + "/" + conversationId + "/" +
                System.currentTimeMillis() + "." + getFileExtension(fileUri);

        StorageReference fileRef = storage.getReference().child(fileName);

        UploadTask uploadTask = fileRef.putFile(fileUri);
        uploadTask.addOnSuccessListener(successListener)
                .addOnFailureListener(failureListener)
                .addOnProgressListener(progressListener);
    }

    private String getFileExtension(Uri uri) {
        // Simple extension detection - you might want to improve this
        String uriString = uri.toString();
        if (uriString.contains(".jpg") || uriString.contains(".jpeg")) return "jpg";
        if (uriString.contains(".png")) return "png";
        if (uriString.contains(".mp4")) return "mp4";
        return "jpg"; // default
    }

    // Add this interface at the top of FirebaseManager class
    public interface OnConversationCreatedListener {
        void onSuccess(String conversationId);
        void onFailure(Exception exception);
    }

    // Update the createConversation method in FirebaseManager
    public void createConversation(List<String> participantIds, String type,
                                   OnConversationCreatedListener listener) {
        DatabaseReference newConversationRef = conversationsRef.push();
        String conversationId = newConversationRef.getKey();

        Conversation conversation = new Conversation(participantIds, type, currentUserId);
        conversation.setConversationId(conversationId);

        newConversationRef.child("meta").setValue(conversation)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Add conversation to each participant's index
                        for (String participantId : participantIds) {
                            database.getReference("user-conversations")
                                    .child(participantId)
                                    .child(conversationId)
                                    .child("lastSeen")
                                    .setValue(System.currentTimeMillis());
                        }
                        listener.onSuccess(conversationId);
                    } else {
                        listener.onFailure(task.getException());
                    }
                });
    }


    // Getters
    public String getCurrentUserId() { return currentUserId; }
    public User getCurrentUserObject() { return currentUser; }
    public boolean isUserLoggedIn() { return auth.getCurrentUser() != null; }
}
