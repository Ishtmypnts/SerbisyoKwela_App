package com.example.serbisyokwela;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class StaffProfile extends AppCompatActivity {

    private static final String TAG = "StaffProfile";

    // UI Elements
    ImageView ivProfile;
    MaterialCardView cardProfilePhoto;
    TextView tvName, tvStaffId, tvDepartment;
    MaterialButton btnLogout, btnPersonalInfo, btnManagedRequests;
    MaterialButton btnReportedIssues, btnSettings, btnHelpSupport;
    LinearLayout navDashboard, navRequests, navReports, navProfile;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Image picker
    ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_profile);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        ivProfile = findViewById(R.id.iv_profile);
        cardProfilePhoto = findViewById(R.id.card_profile_photo);
        tvName = findViewById(R.id.tv_name);
        tvStaffId = findViewById(R.id.tv_staff_id);
        tvDepartment = findViewById(R.id.tv_department);
        btnLogout = findViewById(R.id.btn_logout);
        btnPersonalInfo = findViewById(R.id.btn_personal_info);
        btnManagedRequests = findViewById(R.id.btn_managed_requests);
        btnReportedIssues = findViewById(R.id.btn_reported_issues);
        btnSettings = findViewById(R.id.btn_settings);
        btnHelpSupport = findViewById(R.id.btn_help_support);
        navDashboard = findViewById(R.id.nav_dashboard);
        navRequests = findViewById(R.id.nav_requests);
        navReports = findViewById(R.id.nav_reports);
        navProfile = findViewById(R.id.nav_profile);

        // Load staff profile data from Firestore
        loadStaffProfile();

        // Setup image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        Uri selectedImageUri = result.getData().getData();
                        // Show selected image immediately
                        Glide.with(this)
                                .load(selectedImageUri)
                                .circleCrop()
                                .into(ivProfile);
                        // Upload to Cloudinary
                        uploadProfilePhoto(selectedImageUri);
                    }
                }
        );

        // Tap profile photo to change it
        cardProfilePhoto.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        // Menu item listeners
        btnPersonalInfo.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffEditProfile.class));
        });

        btnManagedRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, ManagedRequestsInfo.class));
        });

        btnReportedIssues.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffReportedIssues.class));
        });

        btnSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffSettings.class));
        });

        btnHelpSupport.setOnClickListener(v -> {
            showHelpSupportModal();
        });

        // Logout button
        btnLogout.setOnClickListener(v -> logoutUser());

        // Back arrow
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
        findViewById(R.id.card_header_profile).setOnClickListener(v -> {
            // Already in StaffProfile, maybe do nothing or recreate
            // Toast.makeText(this, "Already in Profile", Toast.LENGTH_SHORT).show();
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
            // Already here
        });
    }

    /**
     * Load staff profile data from Firestore.
     */
    private void loadStaffProfile() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {

                        // Load name
                        String name = documentSnapshot.getString("name");
                        if (name != null) tvName.setText(name);

                        // Load staff ID
                        String staffId = documentSnapshot.getString("studentId");
                        if (staffId != null && !staffId.isEmpty()) {
                            tvStaffId.setText("Staff ID: " + staffId);
                        } else {
                            tvStaffId.setText("Staff ID: --");
                        }

                        // Load department / office
                        String department = documentSnapshot.getString("department");
                        if (department != null && !department.isEmpty()) {
                            tvDepartment.setText(department);
                        } else {
                            // Fallback: try course field
                            String course = documentSnapshot.getString("course");
                            if (course != null && !course.isEmpty()) {
                                tvDepartment.setText(course);
                            } else {
                                tvDepartment.setText("Staff");
                            }
                        }

                        // Load profile photo
                        String photoUrl = documentSnapshot.getString("profilePhotoUrl");
                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            Glide.with(StaffProfile.this)
                                    .load(photoUrl)
                                    .circleCrop()
                                    .placeholder(R.drawable.student_profile)
                                    .into(ivProfile);
                                    
                            android.widget.ImageView ivHeaderProfile = findViewById(R.id.iv_header_profile);
                            if (ivHeaderProfile != null) {
                                Glide.with(StaffProfile.this)
                                        .load(photoUrl)
                                        .circleCrop()
                                        .placeholder(R.drawable.profile_logo)
                                        .into(ivHeaderProfile);
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Upload profile photo to Cloudinary.
     */
    private void uploadProfilePhoto(Uri imageUri) {
        Toast.makeText(this,
                "Uploading profile photo...",
                Toast.LENGTH_SHORT).show();

        MediaManager.get()
                .upload(imageUri)
                .unsigned("serbisyokwela_reports")
                .callback(new UploadCallback() {

                    @Override
                    public void onStart(String requestId) {}

                    @Override
                    public void onProgress(String requestId,
                                           long bytes, long totalBytes) {}

                    @Override
                    public void onSuccess(String requestId,
                                          Map resultData) {
                        String photoUrl = (String) resultData.get("secure_url");
                        saveProfilePhotoUrl(photoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() ->
                                Toast.makeText(StaffProfile.this,
                                        "Upload failed: " + error.getDescription(),
                                        Toast.LENGTH_LONG).show()
                        );
                    }

                    @Override
                    public void onReschedule(String requestId,
                                             ErrorInfo error) {}
                })
                .dispatch();
    }

    /**
     * Save the uploaded profile photo URL to Firestore.
     */
    private void saveProfilePhotoUrl(String photoUrl) {
        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> update = new HashMap<>();
        update.put("profilePhotoUrl", photoUrl);

        db.collection("users").document(userId)
                .update(update)
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        Toast.makeText(StaffProfile.this,
                                "Profile photo updated!",
                                Toast.LENGTH_SHORT).show();

                        Glide.with(StaffProfile.this)
                                .load(photoUrl)
                                .circleCrop()
                                .into(ivProfile);
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() ->
                            Toast.makeText(StaffProfile.this,
                                    "Failed to save photo: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show()
                    );
                });
    }

    /**
     * Logout with confirmation dialog.
     */
    private void logoutUser() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(StaffProfile.this,
                            LoginScreen.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss())
                .show();
    }
    private void showHelpSupportModal() {
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        android.widget.LinearLayout dialogLayout = new android.widget.LinearLayout(this);
        dialogLayout.setOrientation(android.widget.LinearLayout.VERTICAL);
        dialogLayout.setPadding(60, 40, 60, 40);
        scrollView.addView(dialogLayout);

        // --- Header / Welcome ---
        android.widget.TextView tvWelcome = new android.widget.TextView(this);
        tvWelcome.setText("Staff Help & Support");
        tvWelcome.setTextSize(18);
        tvWelcome.setTextColor(getResources().getColor(R.color.black, getTheme()));
        tvWelcome.setTypeface(null, android.graphics.Typeface.BOLD);
        
        android.widget.LinearLayout.LayoutParams welcomeParams = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        welcomeParams.bottomMargin = 8;
        tvWelcome.setLayoutParams(welcomeParams);
        dialogLayout.addView(tvWelcome);

        android.widget.TextView tvAppDesc = new android.widget.TextView(this);
        tvAppDesc.setText("This portal helps you manage student document requests, "
                + "resolve campus issues, and maintain smooth operations.");
        tvAppDesc.setTextSize(14);
        tvAppDesc.setTextColor(getResources().getColor(R.color.gray_dark, getTheme()));
        dialogLayout.addView(tvAppDesc);

        addDivider(dialogLayout);

        // --- Contact Information ---
        addSectionTitle(dialogLayout, "📧  Technical Support");
        addInfoItem(dialogLayout, "IT Dept Email: it.support@serbisyokwela.app");
        addInfoItem(dialogLayout, "Local: 104");
        addInfoItem(dialogLayout, "Available: Mon–Fri, 8:00 AM – 5:00 PM");

        addDivider(dialogLayout);

        // --- FAQ Section ---
        addSectionTitle(dialogLayout, "❓  Frequently Asked Questions");

        addFaqItem(dialogLayout,
                "How do I manage a document request?",
                "Go to \"Manage Requests\" to view pending requests. "
                        + "You can tap on a request to update its status to "
                        + "Approved, Completed, or Rejected.");

        addFaqItem(dialogLayout,
                "How do I handle reported issues?",
                "Go to \"Reported Issues\". You can review the details "
                        + "of the campus report and update the status once "
                        + "resolved.");

        addFaqItem(dialogLayout,
                "How do I update my profile or department?",
                "Go to Settings → Edit Profile to update your assigned "
                        + "department and current position title.");

        addFaqItem(dialogLayout,
                "A student cannot see their request update?",
                "Ensure that you have successfully saved the new status. "
                        + "The system automatically pushes updates to the student's app.");

        // Show dialog with Exit button
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Help & Support")
                .setView(scrollView)
                .setPositiveButton("Exit", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    /** Helper: add a bold section title to the dialog layout. */
    private void addSectionTitle(android.widget.LinearLayout parent, String title) {
        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText(title);
        tv.setTextSize(15);
        tv.setTextColor(getResources().getColor(R.color.black, getTheme()));
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 16;
        tv.setLayoutParams(params);
        parent.addView(tv);
    }

    /** Helper: add a single-line info item. */
    private void addInfoItem(android.widget.LinearLayout parent, String text) {
        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(getResources().getColor(R.color.gray_dark, getTheme()));
        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 8;
        tv.setLayoutParams(params);
        parent.addView(tv);
    }

    /** Helper: add a FAQ question + answer pair. */
    private void addFaqItem(android.widget.LinearLayout parent, String question, String answer) {
        // Question
        android.widget.TextView tvQ = new android.widget.TextView(this);
        tvQ.setText("Q: " + question);
        tvQ.setTextSize(13);
        tvQ.setTextColor(getResources().getColor(R.color.black, getTheme()));
        tvQ.setTypeface(null, android.graphics.Typeface.BOLD);
        android.widget.LinearLayout.LayoutParams qParams = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        qParams.topMargin = 12;
        tvQ.setLayoutParams(qParams);
        parent.addView(tvQ);

        // Answer
        android.widget.TextView tvA = new android.widget.TextView(this);
        tvA.setText("A: " + answer);
        tvA.setTextSize(13);
        tvA.setTextColor(getResources().getColor(R.color.gray_dark, getTheme()));
        android.widget.LinearLayout.LayoutParams aParams = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        aParams.topMargin = 4;
        aParams.bottomMargin = 8;
        tvA.setLayoutParams(aParams);
        parent.addView(tvA);
    }

    /** Helper: add a horizontal divider. */
    private void addDivider(android.widget.LinearLayout parent) {
        android.view.View divider = new android.view.View(this);
        divider.setBackgroundColor(getResources().getColor(R.color.gray_light, getTheme()));
        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT, 2);
        params.topMargin = 24;
        params.bottomMargin = 24;
        divider.setLayoutParams(params);
        parent.addView(divider);
    }
}
