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

public class StudentProfile extends AppCompatActivity {

    // UI Elements
    ImageView ivProfile;
    MaterialCardView cardProfilePhoto;
    TextView tvName, tvStudentId, tvCourse;
    MaterialButton btnLogout, btnSettings, btnPersonalInfo, btnMyRequests, btnMyReports, btnHelpSupport;
    LinearLayout navHome, navAc, navStudy, navProgress;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Image picker
    ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_profile);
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
        tvStudentId = findViewById(R.id.tv_student_id);
        tvCourse = findViewById(R.id.tv_course);
        btnLogout = findViewById(R.id.btn_logout);
        btnPersonalInfo = findViewById(R.id.btn_personal_info);
        btnMyRequests = findViewById(R.id.btn_my_requests);
        btnMyReports = findViewById(R.id.btn_my_reports);
        btnSettings = findViewById(R.id.btn_settings);
        btnHelpSupport = findViewById(R.id.btn_help_support);
        navHome = findViewById(R.id.nav_home);
        navAc = findViewById(R.id.nav_ac);
        navStudy = findViewById(R.id.nav_study);
        navProgress = findViewById(R.id.nav_progress);

        // Load student data from Firestore
        loadStudentProfile();

        // Setup image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        Uri selectedImageUri = result.getData().getData();
                        // Show selected image immediately (before upload)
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


        btnPersonalInfo.setOnClickListener(v -> {
            startActivity(new Intent(StudentProfile.this,
                    StudentEditProfile.class));
        });

        // Logout button
        btnLogout.setOnClickListener(v -> logoutUser());

        // Settings button
        btnSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentSettings.class));
        });

        btnMyRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentMyRequestsScreen.class));
        });

        btnMyReports.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentCampusReportsScreen.class));
        });

        btnPersonalInfo.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentEditProfile.class));
        });

        btnHelpSupport.setOnClickListener(v -> showHelpSupportDialog());

        // Bottom Navigation
        navHome.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentHomeScreen.class));
            finish();
        });
        navAc.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentMyRequestsScreen.class));
            finish();
        });
        navStudy.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentCampusReportsScreen.class));
            finish();
        });
        navProgress.setOnClickListener(v -> {
            // Already here
        });
    }

    private void loadStudentProfile() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {

                        // Load name
                        String name = documentSnapshot.getString("name");
                        if (name != null) tvName.setText(name);

                        // Load student ID
                        String studentId = documentSnapshot.getString("studentId");
                        if (studentId != null)
                            tvStudentId.setText("Student ID: " + studentId);

                        // Load course (if exists in Firestore)
                        String course = documentSnapshot.getString("course");
                        if (course != null && !course.isEmpty()) {
                            tvCourse.setText(course);
                        }

                        // Load profile photo (if exists)
                        String photoUrl = documentSnapshot.getString("profilePhotoUrl");
                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(photoUrl)
                                    .circleCrop()
                                    .placeholder(R.drawable.student_profile)
                                    .into(ivProfile);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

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

                        // Save URL to Firestore
                        saveProfilePhotoUrl(photoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() ->
                                Toast.makeText(StudentProfile.this,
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

    private void saveProfilePhotoUrl(String photoUrl) {
        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> update = new HashMap<>();
        update.put("profilePhotoUrl", photoUrl);

        db.collection("users").document(userId)
                .update(update)
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        Toast.makeText(StudentProfile.this,
                                "Profile photo updated!",
                                Toast.LENGTH_SHORT).show();

                        // Reload updated photo
                        Glide.with(StudentProfile.this)
                                .load(photoUrl)
                                .circleCrop()
                                .into(ivProfile);
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() ->
                            Toast.makeText(StudentProfile.this,
                                    "Failed to save photo: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show()
                    );
                });
    }

    private void logoutUser() {
        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(StudentProfile.this,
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

    /**
     * Show an informative Help & Support dialog.
     */
    private void showHelpSupportDialog() {
        // Build scrollable dialog content programmatically
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        LinearLayout dialogLayout = new LinearLayout(this);
        dialogLayout.setOrientation(LinearLayout.VERTICAL);
        dialogLayout.setPadding(60, 40, 60, 20);
        scrollView.addView(dialogLayout);

        // --- App Description ---
        TextView tvAppDesc = new TextView(this);
        tvAppDesc.setText("SerbisyoKwela is your one-stop platform for "
                + "requesting academic documents, reporting campus issues, "
                + "and tracking the status of your submissions.");
        tvAppDesc.setTextSize(14);
        tvAppDesc.setTextColor(getResources().getColor(R.color.gray_dark, getTheme()));
        dialogLayout.addView(tvAppDesc);

        addDivider(dialogLayout);

        // --- Contact Information ---
        addSectionTitle(dialogLayout, "📧  Contact Us");
        addInfoItem(dialogLayout, "Email: support@serbisyokwela.app");
        addInfoItem(dialogLayout, "Phone: (02) 8123-4567");
        addInfoItem(dialogLayout, "Office Hours: Mon–Fri, 8:00 AM – 5:00 PM");

        addDivider(dialogLayout);

        // --- FAQ Section ---
        addSectionTitle(dialogLayout, "❓  Frequently Asked Questions");

        addFaqItem(dialogLayout,
                "How do I track my document request?",
                "Go to the \"My Requests\" section from the Home screen "
                        + "or the bottom navigation bar. You can view the "
                        + "status of each request (Pending, Approved, Completed, or Rejected).");

        addFaqItem(dialogLayout,
                "How do I reset my password?",
                "Go to Settings → Change Password. You'll need to enter "
                        + "your current password and then set a new one "
                        + "(minimum 6 characters).");

        addFaqItem(dialogLayout,
                "How do I report a campus issue?",
                "Tap \"Report\" in the bottom navigation bar, then fill "
                        + "out the form with the issue type, location, "
                        + "description, and an optional photo.");

        addFaqItem(dialogLayout,
                "How long does document processing take?",
                "Processing times vary by document type. Most requests "
                        + "are processed within 3–5 working days. You'll "
                        + "receive a notification once your request is ready.");

        addFaqItem(dialogLayout,
                "What payment methods are accepted?",
                "We currently accept GCash and Walk-in Payment. "
                        + "For GCash, upload a screenshot of your receipt "
                        + "during the payment step.");

        // Show dialog with Exit button
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Help & Support")
                .setView(scrollView)
                .setPositiveButton("Exit", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    /** Helper: add a bold section title to the dialog layout. */
    private void addSectionTitle(LinearLayout parent, String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(15);
        tv.setTextColor(getResources().getColor(R.color.black, getTheme()));
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 16;
        tv.setLayoutParams(params);
        parent.addView(tv);
    }

    /** Helper: add a single-line info item. */
    private void addInfoItem(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(getResources().getColor(R.color.gray_dark, getTheme()));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 8;
        tv.setLayoutParams(params);
        parent.addView(tv);
    }

    /** Helper: add a FAQ question + answer pair. */
    private void addFaqItem(LinearLayout parent, String question, String answer) {
        // Question
        TextView tvQ = new TextView(this);
        tvQ.setText("Q: " + question);
        tvQ.setTextSize(13);
        tvQ.setTextColor(getResources().getColor(R.color.black, getTheme()));
        tvQ.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams qParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        qParams.topMargin = 12;
        tvQ.setLayoutParams(qParams);
        parent.addView(tvQ);

        // Answer
        TextView tvA = new TextView(this);
        tvA.setText("A: " + answer);
        tvA.setTextSize(13);
        tvA.setTextColor(getResources().getColor(R.color.gray_dark, getTheme()));
        LinearLayout.LayoutParams aParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        aParams.topMargin = 4;
        aParams.bottomMargin = 8;
        tvA.setLayoutParams(aParams);
        parent.addView(tvA);
    }

    /** Helper: add a horizontal divider. */
    private void addDivider(LinearLayout parent) {
        android.view.View divider = new android.view.View(this);
        divider.setBackgroundColor(getResources().getColor(R.color.gray_light, getTheme()));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 2);
        params.topMargin = 24;
        params.bottomMargin = 24;
        divider.setLayoutParams(params);
        parent.addView(divider);
    }
}