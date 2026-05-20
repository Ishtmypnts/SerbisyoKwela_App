package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class StaffSettings extends AppCompatActivity {

    // UI Elements
    LinearLayout rowEditProfile, rowChangePassword;
    MaterialSwitch swRequestUpdates, swIssueReports, swAppLock;
    LinearLayout navDashboard, navRequests, navReports, navProfile;

    // Firebase
    FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();

        // Connect UI Elements
        rowEditProfile = findViewById(R.id.row_edit_profile);
        rowChangePassword = findViewById(R.id.row_change_password);
        swRequestUpdates = findViewById(R.id.sw_request_updates);
        swIssueReports = findViewById(R.id.sw_issue_reports);
        swAppLock = findViewById(R.id.sw_app_lock);
        navDashboard = findViewById(R.id.nav_dashboard);
        navRequests = findViewById(R.id.nav_requests);
        navReports = findViewById(R.id.nav_reports);
        navProfile = findViewById(R.id.nav_profile);

        // Back arrow
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
        findViewById(R.id.card_header_profile).setOnClickListener(v -> {
            startActivity(new Intent(this, StaffProfile.class));
        });

        // Edit Profile row
        rowEditProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffEditProfile.class));
        });

        // Change Password row
        rowChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        // Toggle switches
        swRequestUpdates.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(this,
                    "Request Updates: " + (isChecked ? "ON" : "OFF"),
                    Toast.LENGTH_SHORT).show();
        });

        swIssueReports.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(this,
                    "Issue Reports: " + (isChecked ? "ON" : "OFF"),
                    Toast.LENGTH_SHORT).show();
        });

        swAppLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(this,
                    "App Lock: " + (isChecked ? "ON" : "OFF"),
                    Toast.LENGTH_SHORT).show();
        });

        // Bottom Navigation
        navDashboard.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffDashboard.class));
            finish();
        });

        navRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffManageRequests.class));
            finish();
        });

        navReports.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffReportedIssues.class));
            finish();
        });

        navProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffProfile.class));
            finish();
        });

        loadHeaderProfileImage();
    }

    private void loadHeaderProfileImage() {
        android.widget.ImageView ivHeaderProfile = findViewById(R.id.iv_header_profile);
        if (ivHeaderProfile == null) return;
        
        if (mAuth.getCurrentUser() != null) {
            String userId = mAuth.getCurrentUser().getUid();
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String photoUrl = documentSnapshot.getString("profilePhotoUrl");
                            if (photoUrl != null && !photoUrl.isEmpty()) {
                                com.bumptech.glide.Glide.with(this)
                                        .load(photoUrl)
                                        .circleCrop()
                                        .placeholder(R.drawable.profile_logo)
                                        .into(ivHeaderProfile);
                            }
                        }
                    });
        }
    }

    /**
     * Show a dialog to change the staff member's password via Firebase Auth.
     */
    private void showChangePasswordDialog() {
        // Build a simple input dialog
        android.widget.LinearLayout dialogLayout = new android.widget.LinearLayout(this);
        dialogLayout.setOrientation(android.widget.LinearLayout.VERTICAL);
        dialogLayout.setPadding(60, 40, 60, 20);

        final com.google.android.material.textfield.TextInputEditText etCurrentPw =
                new com.google.android.material.textfield.TextInputEditText(this);
        etCurrentPw.setHint("Current Password");
        etCurrentPw.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        dialogLayout.addView(etCurrentPw);

        final com.google.android.material.textfield.TextInputEditText etNewPw =
                new com.google.android.material.textfield.TextInputEditText(this);
        etNewPw.setHint("New Password");
        etNewPw.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        android.widget.LinearLayout.LayoutParams params =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = 24;
        etNewPw.setLayoutParams(params);
        dialogLayout.addView(etNewPw);

        final com.google.android.material.textfield.TextInputEditText etConfirmPw =
                new com.google.android.material.textfield.TextInputEditText(this);
        etConfirmPw.setHint("Confirm New Password");
        etConfirmPw.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        android.widget.LinearLayout.LayoutParams params2 =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        params2.topMargin = 24;
        etConfirmPw.setLayoutParams(params2);
        dialogLayout.addView(etConfirmPw);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setView(dialogLayout)
                .setPositiveButton("Update", (dialog, which) -> {
                    String currentPw = etCurrentPw.getText().toString().trim();
                    String newPw = etNewPw.getText().toString().trim();
                    String confirmPw = etConfirmPw.getText().toString().trim();

                    if (currentPw.isEmpty() || newPw.isEmpty() || confirmPw.isEmpty()) {
                        Toast.makeText(this, "All fields are required.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!newPw.equals(confirmPw)) {
                        Toast.makeText(this, "New passwords do not match.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (newPw.length() < 6) {
                        Toast.makeText(this,
                                "Password must be at least 6 characters.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    updatePassword(currentPw, newPw);
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Re-authenticate and update the password via Firebase Auth.
     */
    private void updatePassword(String currentPw, String newPw) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) return;

        // Re-authenticate first
        user.reauthenticate(
                EmailAuthProvider.getCredential(user.getEmail(), currentPw))
                .addOnSuccessListener(aVoid -> {
                    // Now update the password
                    user.updatePassword(newPw)
                            .addOnSuccessListener(aVoid2 -> {
                                Toast.makeText(this,
                                        "Password updated successfully!",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this,
                                        "Failed: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Current password is incorrect.",
                            Toast.LENGTH_LONG).show();
                });
    }
}
