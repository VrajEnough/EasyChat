package com.example.easychat.managers;

import android.net.Uri;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

public class FileUploadManager {
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB

    private FirebaseStorage storage;
    private String currentUserId;

    public FileUploadManager() {
        storage = FirebaseStorage.getInstance();
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    public void uploadImage(Uri imageUri, String conversationId,
                            OnUploadCompleteListener listener) {
        String fileName = "images/" + currentUserId + "/" + conversationId + "/" +
                System.currentTimeMillis() + ".jpg";

        StorageReference storageRef = storage.getReference().child(fileName);

        UploadTask uploadTask = storageRef.putFile(imageUri);

        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) /
                    taskSnapshot.getTotalByteCount();
            listener.onProgress((int) progress);
        }).addOnSuccessListener(taskSnapshot -> {
            storageRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                listener.onSuccess(downloadUri.toString(), "image");
            });
        }).addOnFailureListener(listener::onFailure);
    }

    public interface OnUploadCompleteListener {
        void onSuccess(String downloadUrl, String fileType);
        void onFailure(Exception exception);
        void onProgress(int progress);
    }
}
