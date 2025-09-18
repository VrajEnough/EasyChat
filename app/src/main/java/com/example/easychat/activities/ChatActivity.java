package com.example.easychat.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.easychat.R;
import com.example.easychat.adapters.ChatMessageAdapter;
import com.example.easychat.models.ChatMessage;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {
    private static final int MESSAGES_PER_PAGE = 50;
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private RecyclerView messagesRecyclerView;
    private EditText messageEditText;
    private Button sendButton;
    private SwipeRefreshLayout swipeRefreshLayout;

    private ChatMessageAdapter adapter;
    private List<ChatMessage> messagesList;
    private LinearLayoutManager layoutManager;

    private DatabaseReference conversationRef;
    private DatabaseReference messagesRef;
    private DatabaseReference typingRef;
    private ValueEventListener messagesListener;
    private ValueEventListener typingListener;

    private String conversationId;
    private String currentUserId;
    private String currentUserName;
    private boolean isLoadingMore = false;
    private String lastMessageKey = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        initializeViews();
        setupFirebaseReferences();
        setupRecyclerView();
        setupMessageInput();
        loadInitialMessages();
        setupTypingIndicator();
        setupPresence();
    }

    private void initializeViews() {
        messagesRecyclerView = findViewById(R.id.messagesRecyclerView);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);

        conversationId = getIntent().getStringExtra("conversationId");
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        currentUserName = FirebaseAuth.getInstance().getCurrentUser().getDisplayName();

        messagesList = new ArrayList<>();
    }

    private void setupFirebaseReferences() {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        conversationRef = database.getReference("conversations").child(conversationId);
        messagesRef = conversationRef.child("messages");
        typingRef = database.getReference("typing").child(conversationId);
    }

    private void setupRecyclerView() {
        adapter = new ChatMessageAdapter(messagesList, currentUserId);
        layoutManager = new LinearLayoutManager(this);
        layoutManager.setReverseLayout(true);
        layoutManager.setStackFromEnd(true);

        messagesRecyclerView.setLayoutManager(layoutManager);
        messagesRecyclerView.setAdapter(adapter);

        // Pagination setup
        swipeRefreshLayout.setOnRefreshListener(this::loadMoreMessages);

        messagesRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null && layoutManager.findLastVisibleItemPosition()
                        == messagesList.size() - 1 && !isLoadingMore) {
                    loadMoreMessages();
                }
            }
        });
    }

    private void setupMessageInput() {
        messageEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s.toString().trim().length() > 0;
                sendButton.setEnabled(hasText);

                if (hasText) {
                    updateTypingStatus(true);
                } else {
                    updateTypingStatus(false);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        sendButton.setOnClickListener(v -> sendMessage());

        // Character limit
        messageEditText.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(MAX_MESSAGE_LENGTH)
        });
    }

    private void loadInitialMessages() {
        Query query = messagesRef.orderByKey().limitToLast(MESSAGES_PER_PAGE);

        messagesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                messagesList.clear();

                for (DataSnapshot messageSnapshot : snapshot.getChildren()) {
                    ChatMessage message = messageSnapshot.getValue(ChatMessage.class);
                    if (message != null) {
                        message.setMessageId(messageSnapshot.getKey());
                        messagesList.add(0, message);
                        markMessageAsSeen(message.getMessageId());
                    }
                }

                if (!messagesList.isEmpty()) {
                    lastMessageKey = messagesList.get(messagesList.size() - 1).getMessageId();
                }

                adapter.notifyDataSetChanged();
                messagesRecyclerView.scrollToPosition(0);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ChatActivity", "Failed to load messages", error.toException());
            }
        };

        query.addValueEventListener(messagesListener);
    }

    private void loadMoreMessages() {
        if (isLoadingMore || lastMessageKey == null) {
            swipeRefreshLayout.setRefreshing(false);
            return;
        }

        isLoadingMore = true;

        Query query = messagesRef.orderByKey().endBefore(lastMessageKey).limitToLast(MESSAGES_PER_PAGE);

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatMessage> olderMessages = new ArrayList<>();

                for (DataSnapshot messageSnapshot : snapshot.getChildren()) {
                    ChatMessage message = messageSnapshot.getValue(ChatMessage.class);
                    if (message != null) {
                        message.setMessageId(messageSnapshot.getKey());
                        olderMessages.add(message);
                    }
                }

                if (!olderMessages.isEmpty()) {
                    Collections.reverse(olderMessages);
                    messagesList.addAll(olderMessages);
                    lastMessageKey = olderMessages.get(0).getMessageId();

                    adapter.notifyItemRangeInserted(messagesList.size() - olderMessages.size(),
                            olderMessages.size());
                }

                isLoadingMore = false;
                swipeRefreshLayout.setRefreshing(false);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                isLoadingMore = false;
                swipeRefreshLayout.setRefreshing(false);
                Log.e("ChatActivity", "Failed to load more messages", error.toException());
            }
        });
    }

    private void sendMessage() {
        String messageText = messageEditText.getText().toString().trim();
        if (messageText.isEmpty()) return;

        ChatMessage message = new ChatMessage(messageText, currentUserId, currentUserName);

        // Optimistic UI update
        String tempId = "temp_" + System.currentTimeMillis();
        message.setMessageId(tempId);
        messagesList.add(0, message);
        adapter.notifyItemInserted(0);
        messagesRecyclerView.scrollToPosition(0);

        messageEditText.setText("");
        updateTypingStatus(false);

        // Send to Firebase
        DatabaseReference newMessageRef = messagesRef.push();
        message.setMessageId(newMessageRef.getKey());
        message.setTimestamp(System.currentTimeMillis());

        newMessageRef.setValue(message).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Remove temp message and update conversation
                messagesList.removeIf(msg -> msg.getMessageId().equals(tempId));
                updateConversationLastMessage(messageText);

                // Mark as seen by sender
                markMessageAsSeen(message.getMessageId());
            } else {
                // Handle error - show retry option
                showMessageError(tempId);
            }
        });
    }

    private void markMessageAsSeen(String messageId) {
        messagesRef.child(messageId).child("seenBy").child(currentUserId)
                .setValue(System.currentTimeMillis());
    }

    private void updateTypingStatus(boolean isTyping) {
        if (isTyping) {
            typingRef.child(currentUserId).setValue(System.currentTimeMillis());
        } else {
            typingRef.child(currentUserId).removeValue();
        }
    }

    private void setupTypingIndicator() {
        typingListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> typingUsers = new ArrayList<>();

                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    String userId = userSnapshot.getKey();
                    if (!userId.equals(currentUserId)) {
                        Long timestamp = userSnapshot.getValue(Long.class);
                        if (timestamp != null &&
                                System.currentTimeMillis() - timestamp < 5000) { // 5 seconds
                            typingUsers.add(userId);
                        }
                    }
                }

                updateTypingIndicatorUI(typingUsers);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("ChatActivity", "Failed to setup typing indicator", error.toException());
            }
        };

        typingRef.addValueEventListener(typingListener);
    }

    private void setupPresence() {
        DatabaseReference presenceRef = FirebaseDatabase.getInstance()
                .getReference("presence").child(currentUserId);

        presenceRef.child("online").setValue(true);
        presenceRef.child("lastActive").setValue(System.currentTimeMillis());

        presenceRef.child("online").onDisconnect().setValue(false);
        presenceRef.child("lastActive").onDisconnect().setValue(System.currentTimeMillis());
    }

    private void updateConversationLastMessage(String messageText) {
        if (conversationId != null) {
            Map<String, Object> updates = new HashMap<>();
            updates.put("lastMessage", messageText);
            updates.put("lastMessageTime", System.currentTimeMillis());

            conversationRef.child("meta").updateChildren(updates)
                    .addOnCompleteListener(task -> {
                        if (!task.isSuccessful()) {
                            Log.e("ChatActivity", "Failed to update last message", task.getException());
                        }
                    });
        }
    }

    private void updateTypingIndicatorUI(List<String> typingUsers) {
        TextView typingIndicator = findViewById(R.id.typingIndicator);

        if (typingUsers.isEmpty()) {
            typingIndicator.setVisibility(View.GONE);
        } else {
            typingIndicator.setVisibility(View.VISIBLE);

            if (typingUsers.size() == 1) {
                typingIndicator.setText("Someone is typing...");
            } else {
                typingIndicator.setText(typingUsers.size() + " people are typing...");
            }
        }
    }

    private void showMessageError(String tempMessageId) {
        // Find the message with tempId and show retry option
        for (int i = 0; i < messagesList.size(); i++) {
            ChatMessage msg = messagesList.get(i);
            if (msg.getMessageId().equals(tempMessageId)) {
                // Add error state to message
                showRetryDialog(tempMessageId, msg.getText());
                break;
            }
        }
    }

    private void showRetryDialog(String tempMessageId, String messageText) {
        new AlertDialog.Builder(this)
                .setTitle("Message Failed")
                .setMessage("Failed to send message. Try again?")
                .setPositiveButton("Retry", (dialog, which) -> {
                    retryMessage(tempMessageId, messageText);
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    // Remove failed message from list
                    messagesList.removeIf(msg -> msg.getMessageId().equals(tempMessageId));
                    adapter.notifyDataSetChanged();
                })
                .show();
    }

    private void retryMessage(String tempMessageId, String messageText) {
        // Remove the failed message
        messagesList.removeIf(msg -> msg.getMessageId().equals(tempMessageId));

        // Create and send new message
        ChatMessage retryMessage = new ChatMessage(messageText, currentUserId, currentUserName);

        // Add to UI optimistically again
        String newTempId = "temp_" + System.currentTimeMillis();
        retryMessage.setMessageId(newTempId);
        messagesList.add(0, retryMessage);
        adapter.notifyItemInserted(0);
        messagesRecyclerView.scrollToPosition(0);

        // Send to Firebase
        DatabaseReference newMessageRef = messagesRef.push();
        retryMessage.setMessageId(newMessageRef.getKey());
        retryMessage.setTimestamp(System.currentTimeMillis());

        newMessageRef.setValue(retryMessage).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Remove temp message and update conversation
                messagesList.removeIf(msg -> msg.getMessageId().equals(newTempId));
                updateConversationLastMessage(messageText);
                markMessageAsSeen(retryMessage.getMessageId());
            } else {
                // Handle error again
                showMessageError(newTempId);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (messagesListener != null) {
            messagesRef.removeEventListener(messagesListener);
        }
        if (typingListener != null) {
            typingRef.removeEventListener(typingListener);
        }
        updateTypingStatus(false);
    }
}
