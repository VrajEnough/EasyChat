package com.example.easychat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.widget.Toolbar;

import com.example.easychat.R;
import com.example.easychat.adapters.UserListAdapter;
import com.example.easychat.managers.FirebaseManager;
import com.example.easychat.models.User;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView usersRecyclerView;
    private UserListAdapter userAdapter;
    private List<User> usersList;
    private FloatingActionButton fabGroupChat, fabBroadcast;
    private Toolbar toolbar;

    private FirebaseManager firebaseManager;
    private boolean isSelectionMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseManager = FirebaseManager.getInstance();

        // Check if user is logged in
        if (!firebaseManager.isUserLoggedIn()) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        initializeViews();
        setupToolbar();
        setupRecyclerView();
        setupFABs();
        loadUsers();
    }

    private void initializeViews() {
        usersRecyclerView = findViewById(R.id.usersRecyclerView);
        fabGroupChat = findViewById(R.id.fabGroupChat);
        fabBroadcast = findViewById(R.id.fabBroadcast);
        toolbar = findViewById(R.id.toolbar);

        usersList = new ArrayList<>();
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Event Chat");
        }
    }

    private void setupRecyclerView() {
        userAdapter = new UserListAdapter(usersList, new UserListAdapter.OnUserClickListener() {
            @Override
            public void onUserClick(User user) {
                if (isSelectionMode) {
                    userAdapter.toggleUserSelection(user.getUid());
                    updateSelectionUI();
                } else {
                    startChatWithUser(user);
                }
            }

            @Override
            public void onUserLongClick(User user) {
                if (!isSelectionMode) {
                    enterSelectionMode();
                    userAdapter.toggleUserSelection(user.getUid());
                    updateSelectionUI();
                }
            }
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        usersRecyclerView.setLayoutManager(layoutManager);
        usersRecyclerView.setAdapter(userAdapter);
    }

    private void setupFABs() {
        fabGroupChat.setOnClickListener(v -> {
            if (userAdapter.getSelectedUsers().size() >= 2) {
                createGroupChat();
            } else {
                Toast.makeText(this, "Select at least 2 users for group chat", Toast.LENGTH_SHORT).show();
                enterSelectionMode();
            }
        });

        fabBroadcast.setOnClickListener(v -> {
            if (userAdapter.getSelectedUsers().size() >= 1) {
                createBroadcast();
            } else {
                Toast.makeText(this, "Select at least 1 user for broadcast", Toast.LENGTH_SHORT).show();
                enterSelectionMode();
            }
        });
    }

    private void loadUsers() {
        firebaseManager.getAllUsers(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                usersList.clear();
                String currentUserId = firebaseManager.getCurrentUserId();

                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    User user = userSnapshot.getValue(User.class);
                    if (user != null && !user.getUid().equals(currentUserId)) {
                        usersList.add(user);
                    }
                }

                userAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Failed to load users: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startChatWithUser(User user) {
        // Create 1-to-1 conversation
        List<String> participants = Arrays.asList(firebaseManager.getCurrentUserId(), user.getUid());

        firebaseManager.createConversation(participants, "1-to-1", new FirebaseManager.OnConversationCreatedListener() {
            @Override
            public void onSuccess(String conversationId) {
                Intent chatIntent = new Intent(MainActivity.this, ChatActivity.class);
                chatIntent.putExtra("conversationId", conversationId);
                chatIntent.putExtra("chatTitle", user.getName());
                startActivity(chatIntent);
            }

            @Override
            public void onFailure(Exception exception) {
                Toast.makeText(MainActivity.this, "Failed to create chat: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createGroupChat() {
        List<String> selectedUserIds = new ArrayList<>(userAdapter.getSelectedUsers());
        selectedUserIds.add(firebaseManager.getCurrentUserId()); // Add current user

        firebaseManager.createConversation(selectedUserIds, "group", new FirebaseManager.OnConversationCreatedListener() {
            @Override
            public void onSuccess(String conversationId) {
                Intent chatIntent = new Intent(MainActivity.this, ChatActivity.class);
                chatIntent.putExtra("conversationId", conversationId);
                chatIntent.putExtra("chatTitle", "Group Chat (" + selectedUserIds.size() + ")");
                startActivity(chatIntent);

                exitSelectionMode();
            }

            @Override
            public void onFailure(Exception exception) {
                Toast.makeText(MainActivity.this, "Failed to create group chat: " + exception.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createBroadcast() {
        List<String> selectedUserIds = new ArrayList<>(userAdapter.getSelectedUsers());

        // For now, show a message that broadcast will be implemented later
        Toast.makeText(this, "Broadcast feature coming soon!", Toast.LENGTH_SHORT).show();

        exitSelectionMode();
    }

    private void enterSelectionMode() {
        isSelectionMode = true;
        userAdapter.setSelectionMode(true);

        // Fixed: Use getSupportActionBar() instead of getActionBar()
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Select Users");
        }

        fabGroupChat.setVisibility(View.VISIBLE);
        fabBroadcast.setVisibility(View.VISIBLE);
    }

    private void exitSelectionMode() {
        isSelectionMode = false;
        userAdapter.setSelectionMode(false);
        userAdapter.clearSelection();

        // Fixed: Use getSupportActionBar() instead of getActionBar()
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Event Chat");
        }

        fabGroupChat.setVisibility(View.GONE);
        fabBroadcast.setVisibility(View.GONE);
    }

    private void updateSelectionUI() {
        int selectedCount = userAdapter.getSelectedUsers().size();
        // Fixed: Use getSupportActionBar() instead of getActionBar()
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(selectedCount + " selected");
        }
    }

    @Override
    public void onBackPressed() {
        if (isSelectionMode) {
            exitSelectionMode();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            firebaseManager.logoutUser();
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
