package com.example.easychat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.easychat.R;
import com.example.easychat.models.ChatMessage;

import org.jspecify.annotations.NonNull;

import java.util.List;

public class ChatMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    private List<ChatMessage> messages;
    private String currentUserId;

    public ChatMessageAdapter(List<ChatMessage> messages, String currentUserId) {
        this.messages = messages;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getItemViewType(int position) {
        ChatMessage message = messages.get(position);
        return message.getSenderId().equals(currentUserId) ?
                VIEW_TYPE_SENT : VIEW_TYPE_RECEIVED;
    }

    @androidx.annotation.NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        if (viewType == VIEW_TYPE_SENT) {
            View view = inflater.inflate(R.layout.item_message_sent, parent, false);
            return new SentMessageViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_message_received, parent, false);
            return new ReceivedMessageViewHolder(view);
        }
    }
    @Override
    public void onBindViewHolder(RecyclerView.@NonNull ViewHolder holder, int position) {
        ChatMessage message = messages.get(position);

        if (holder instanceof SentMessageViewHolder) {
            ((SentMessageViewHolder) holder).bind(message);
        } else if (holder instanceof ReceivedMessageViewHolder) {
            ((ReceivedMessageViewHolder) holder).bind(message);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    class SentMessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        TextView timestamp;
        TextView seenStatus;

        SentMessageViewHolder(View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageText);
            timestamp = itemView.findViewById(R.id.messageTime);  // Matches layout
            seenStatus = itemView.findViewById(R.id.seenStatus);  // Matches layout
        }

        void bind(ChatMessage message) {
            messageText.setText(message.getText());
            timestamp.setText(formatTimestamp(message.getTimestamp()));

            // Show seen by status
            if (message.getSeenBy() != null && message.getSeenBy().size() > 1) {
                seenStatus.setText("Seen by " + (message.getSeenBy().size() - 1));
                seenStatus.setVisibility(View.VISIBLE);
            } else {
                seenStatus.setVisibility(View.GONE);
            }
        }
    }

    class ReceivedMessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        TextView senderName;
        TextView timestamp;

        ReceivedMessageViewHolder(View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageText);
            senderName = itemView.findViewById(R.id.senderName);
            timestamp = itemView.findViewById(R.id.messageTime);  // Matches layout
        }

        void bind(ChatMessage message) {
            messageText.setText(message.getText());
            senderName.setText(message.getSenderName());
            timestamp.setText(formatTimestamp(message.getTimestamp()));
        }
    }

    private String formatTimestamp(long timestamp) {
        return android.text.format.DateFormat.format("HH:mm", timestamp).toString();
    }

}
