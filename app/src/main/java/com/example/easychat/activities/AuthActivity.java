package com.example.easychat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.easychat.R;
import com.example.easychat.managers.FirebaseManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class AuthActivity extends AppCompatActivity {
    private TextInputEditText emailEditText, passwordEditText;
    private MaterialButton loginButton, registerButton;
    private ProgressBar progressBar;
    private TextView errorTextView;

    private FirebaseManager firebaseManager;
    private boolean isLoginMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseManager = FirebaseManager.getInstance();

        // Check if user is already logged in
        if (firebaseManager.isUserLoggedIn()) {
            navigateToMain();
            return;
        }

        setContentView(R.layout.activity_auth);

        initializeViews();
        setupClickListeners();
        setupTextWatchers();
    }

    private void initializeViews() {
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        registerButton = findViewById(R.id.registerButton);
        progressBar = findViewById(R.id.progressBar);
        errorTextView = findViewById(R.id.errorTextView);

        // Initially hide progress and error
        progressBar.setVisibility(View.GONE);
        errorTextView.setVisibility(View.GONE);
    }

    private void setupClickListeners() {
        loginButton.setOnClickListener(v -> {
            if (isLoginMode) {
                performLogin();
            } else {
                performRegister();
            }
        });

        registerButton.setOnClickListener(v -> toggleAuthMode());
    }

    private void setupTextWatchers() {
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validateInputs();
                hideError();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        emailEditText.addTextChangedListener(textWatcher);
        passwordEditText.addTextChangedListener(textWatcher);
    }

    private void performLogin() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (!validateInputs()) {
            return;
        }

        showLoading(true);

        firebaseManager.loginUser(email, password, task -> {
            showLoading(false);

            if (task.isSuccessful()) {
                showToast("Login successful!");
                navigateToMain();
            } else {
                String errorMessage = getErrorMessage(task.getException());
                showError(errorMessage);
            }
        });
    }

    private void performRegister() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (!validateInputs()) {
            return;
        }

        // For registration, we'll use the email username as display name
        String displayName = email.substring(0, email.indexOf("@"));

        showLoading(true);

        firebaseManager.registerUser(email, password, displayName, task -> {
            showLoading(false);

            if (task.isSuccessful()) {
                showToast("Registration successful!");
                navigateToMain();
            } else {
                String errorMessage = getErrorMessage(task.getException());
                showError(errorMessage);
            }
        });
    }

    private void toggleAuthMode() {
        isLoginMode = !isLoginMode;
        updateUI();
        hideError();
    }

    private void updateUI() {
        if (isLoginMode) {
            loginButton.setText("Login");
            registerButton.setText("Create Account");
            loginButton.setBackgroundColor(ContextCompat.getColor(this, R.color.primary_color));
            registerButton.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent));
        } else {
            loginButton.setText("Create Account");
            registerButton.setText("Back to Login");
            loginButton.setBackgroundColor(ContextCompat.getColor(this, R.color.primary_color));
            registerButton.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent));
        }
    }

    private boolean validateInputs() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        // Validate email
        if (email.isEmpty()) {
            showError("Email is required");
            emailEditText.requestFocus();
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Please enter a valid email address");
            emailEditText.requestFocus();
            return false;
        }

        // Validate password
        if (password.isEmpty()) {
            showError("Password is required");
            passwordEditText.requestFocus();
            return false;
        }

        if (password.length() < 6) {
            showError("Password must be at least 6 characters");
            passwordEditText.requestFocus();
            return false;
        }

        // Enable login button
        loginButton.setEnabled(true);
        return true;
    }

    private void showLoading(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            loginButton.setEnabled(false);
            registerButton.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            loginButton.setEnabled(true);
            registerButton.setEnabled(true);
        }
    }

    private void showError(String message) {
        errorTextView.setText(message);
        errorTextView.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        errorTextView.setVisibility(View.GONE);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private String getErrorMessage(Exception exception) {
        if (exception == null) {
            return "An unknown error occurred";
        }

        String message = exception.getMessage();
        if (message == null) {
            return "Authentication failed";
        }

        // Firebase-specific error handling
        if (message.contains("email address is badly formatted")) {
            return "Please enter a valid email address";
        } else if (message.contains("password is invalid")) {
            return "Invalid password";
        } else if (message.contains("no user record")) {
            return "No account found with this email";
        } else if (message.contains("email address is already in use")) {
            return "An account with this email already exists";
        } else if (message.contains("password is too weak")) {
            return "Password is too weak. Please choose a stronger password";
        } else if (message.contains("network error")) {
            return "Network error. Please check your connection";
        } else if (message.contains("too many requests")) {
            return "Too many attempts. Please try again later";
        } else {
            return "Authentication failed: " + message;
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (!isLoginMode) {
            toggleAuthMode();
        } else {
            super.onBackPressed();
        }
    }
}
