package com.example.easychat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.easychat.R;
import com.example.easychat.models.User;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.hdodenhof.circleimageview.CircleImageView;
public class UserListAdapter extends RecyclerView.Adapter<UserListAdapter.UserViewHolder> {
    private List<User> users;
    private Set<String> selectedUserIds;
    private boolean isSelectionMode;
    private OnUserClickListener listener;

    public UserListAdapter(List<User> users, OnUserClickListener listener) {
        this.users = users;
        this.listener = listener;
        this.selectedUserIds = new HashSet<>();
        this.isSelectionMode = false;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    // Selection Methods
    public void setSelectionMode(boolean selectionMode) {
        this.isSelectionMode = selectionMode;
        if (!selectionMode) {
            clearSelection();
        }
        notifyDataSetChanged();
    }

    public void toggleUserSelection(String userId) {
        if (selectedUserIds.contains(userId)) {
            selectedUserIds.remove(userId);
        } else {
            selectedUserIds.add(userId);
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectedUserIds.clear();
        notifyDataSetChanged();
    }

    public Set<String> getSelectedUsers() {
        return new HashSet<>(selectedUserIds);
    }

    public boolean isUserSelected(String userId) {
        return selectedUserIds.contains(userId);
    }

    // Interface for click events
    public interface OnUserClickListener {
        void onUserClick(User user);
        void onUserLongClick(User user);
    }

    // ViewHolder Class
    class UserViewHolder extends RecyclerView.ViewHolder {
        private CircleImageView userAvatar;
        private TextView userName;
        private TextView userStatus;
        private CheckBox userCheckbox;
        private TextView unreadCountBadge;
        private View onlineIndicator;

        UserViewHolder(View itemView) {
            super(itemView);
            userAvatar = itemView.findViewById(R.id.userAvatar);
            userName = itemView.findViewById(R.id.userName);
            userStatus = itemView.findViewById(R.id.userStatus);
            userCheckbox = itemView.findViewById(R.id.userCheckbox);
            unreadCountBadge = itemView.findViewById(R.id.unreadCountBadge);
            onlineIndicator = itemView.findViewById(R.id.onlineIndicator);

            // Set click listeners
            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onUserClick(users.get(position));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onUserLongClick(users.get(position));
                    return true;
                }
                return false;
            });

            // Checkbox click handling
            userCheckbox.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    User user = users.get(position);
                    toggleUserSelection(user.getUid());
                }
            });
        }

        void bind(User user) {
            // Set user name
            userName.setText(user.getName());

            // Set user status (online/offline with time)
            userStatus.setText(user.getStatusText());

            // Set status text color based on online status
            if (user.isOnline()) {
                userStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.online_color));
            } else {
                userStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_secondary));
            }

            // Load user avatar
            if (user.getProfileImageUrl() != null && !user.getProfileImageUrl().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(user.getProfileImageUrl())
                        .placeholder(R.drawable.default_avatar)
                        .error(R.drawable.default_avatar)
                        .into(userAvatar);
            } else {
                userAvatar.setImageResource(R.drawable.default_avatar);
            }

            // Show/hide online indicator
            if (onlineIndicator != null) {
                onlineIndicator.setVisibility(user.isOnline() ? View.VISIBLE : View.GONE);
            }

            // Handle selection mode
            if (isSelectionMode) {
                userCheckbox.setVisibility(View.VISIBLE);
                userCheckbox.setChecked(isUserSelected(user.getUid()));

                // Change background for selected items
                if (isUserSelected(user.getUid())) {
                    itemView.setBackgroundColor(ContextCompat.getColor(itemView.getContext(),
                            R.color.primary_container));
                } else {
                    itemView.setBackgroundColor(ContextCompat.getColor(itemView.getContext(),
                            android.R.color.transparent));
                }
            } else {
                userCheckbox.setVisibility(View.GONE);
                itemView.setBackgroundColor(ContextCompat.getColor(itemView.getContext(),
                        android.R.color.transparent));
            }

            // Hide unread count for now (will be implemented with conversations)
            unreadCountBadge.setVisibility(View.GONE);
        }
    }
}
