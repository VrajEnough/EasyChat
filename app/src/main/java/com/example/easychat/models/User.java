package com.example.easychat.models;
public class User {
    private String uid;
    private String name;
    private String email;
    private String profileImageUrl;
    private boolean online;
    private long lastActive;
    private String fcmToken; // For future push notifications

    public User() {
        // Default constructor required for Firebase
    }

    public User(String uid, String name, String email) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.online = false;
        this.lastActive = System.currentTimeMillis();
    }

    // Getters
    public String getUid() { return uid; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public boolean isOnline() { return online; }
    public long getLastActive() { return lastActive; }
    public String getFcmToken() { return fcmToken; }

    // Setters
    public void setUid(String uid) { this.uid = uid; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
    public void setOnline(boolean online) { this.online = online; }
    public void setLastActive(long lastActive) { this.lastActive = lastActive; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }

    public String getStatusText() {
        if (online) {
            return "Online";
        } else {
            long timeDiff = System.currentTimeMillis() - lastActive;
            if (timeDiff < 60000) { // Less than 1 minute
                return "Just now";
            } else if (timeDiff < 3600000) { // Less than 1 hour
                long minutes = timeDiff / 60000;
                return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
            } else if (timeDiff < 86400000) { // Less than 1 day
                long hours = timeDiff / 3600000;
                return hours + (hours == 1 ? " hour ago" : " hours ago");
            } else {
                return android.text.format.DateFormat.format("MMM dd", lastActive).toString();
            }
        }
    }
}

