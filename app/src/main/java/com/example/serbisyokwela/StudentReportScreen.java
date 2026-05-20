package com.example.serbisyokwela;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class StudentReportScreen extends AppCompatActivity {

    // UI Elements
    MaterialToolbar toolbar;
    TextInputEditText etTitle, etDescription;
    MaterialCardView cardUploadImage;
    LinearLayout layoutDefault, navHome, navAc, navStudy, navProgress;
    ImageView ivPreview;
    MaterialButton btnSubmitIssue;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Selected image URI
    Uri selectedImageUri = null;

    // Image picker launcher
    ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_report_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Check if user is blacklisted
        checkIfBlacklisted();

        // Connect UI Elements
        toolbar = findViewById(R.id.toolbar);
        etTitle = findViewById(R.id.et_title);
        etDescription = findViewById(R.id.et_description);
        cardUploadImage = findViewById(R.id.card_upload_image);
        layoutDefault = findViewById(R.id.layout_default);
        ivPreview = findViewById(R.id.iv_preview);
        btnSubmitIssue = findViewById(R.id.btn_submit_issue);
        navHome = findViewById(R.id.nav_home);
        navAc = findViewById(R.id.nav_ac);
        navStudy = findViewById(R.id.nav_study);
        navProgress = findViewById(R.id.nav_progress);

        // Toolbar back button
        toolbar.setNavigationOnClickListener(v -> finish());

        // Setup image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        selectedImageUri = result.getData().getData();

                        // ✅ Hide default icon
                        layoutDefault.setVisibility(View.GONE);

                        // ✅ Show image preview inside card
                        ivPreview.setVisibility(View.VISIBLE);
                        ivPreview.setImageURI(selectedImageUri);

                        Toast.makeText(this,
                                "Image selected!",
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // Upload card click — open gallery
        cardUploadImage.setOnClickListener(v -> openGallery());

        // Submit button
        btnSubmitIssue.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String description = etDescription.getText().toString().trim();

            // Validate inputs
            if (title.isEmpty()) {
                etTitle.setError("Title is required");
                etTitle.requestFocus();
                return;
            }
            if (description.isEmpty()) {
                etDescription.setError("Description is required");
                etDescription.requestFocus();
                return;
            }
            if (selectedImageUri == null) {
                Toast.makeText(this,
                        "Please upload an image as evidence",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Start upload process
            uploadImageToCloudinary(title, description);
        });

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
            // Already here
        });
        navProgress.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentProfile.class));
            finish();
        });
    }

    private void openGallery() {
        Intent intent = new Intent(
                Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    private void checkIfBlacklisted() {
        if (mAuth.getCurrentUser() != null) {
            db.collection("users").document(mAuth.getCurrentUser().getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Boolean isBlacklisted = documentSnapshot.getBoolean("isBlacklisted");
                            if (isBlacklisted != null && isBlacklisted) {
                                new androidx.appcompat.app.AlertDialog.Builder(this)
                                        .setTitle("Account Restricted")
                                        .setMessage("You have been blacklisted from submitting reports due to previous violations.")
                                        .setPositiveButton("OK", (dialog, which) -> finish())
                                        .setCancelable(false)
                                        .show();
                            }
                        }
                    });
        }
    }

    private void uploadImageToCloudinary(String title, String description) {

        // Show loading state
        btnSubmitIssue.setEnabled(false);
        btnSubmitIssue.setText("Submitting report...");

        // ✅ Check if MediaManager is initialized
        try {
            MediaManager.get();
        } catch (Exception e) {
            runOnUiThread(() -> {
                btnSubmitIssue.setEnabled(true);
                btnSubmitIssue.setText("SUBMIT REPORT");
                Toast.makeText(this,
                        "Image service not ready. Please restart the app.",
                        Toast.LENGTH_LONG).show();
            });
            return;
        }

        MediaManager.get()
                .upload(selectedImageUri)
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
                        // ✅ Get uploaded image URL
                        String photoUrl = (String) resultData.get("secure_url");

                        if (photoUrl == null || photoUrl.isEmpty()) {
                            runOnUiThread(() -> {
                                btnSubmitIssue.setEnabled(true);
                                btnSubmitIssue.setText("SUBMIT REPORT");
                                Toast.makeText(StudentReportScreen.this,
                                        "Failed to get image URL. Try again.",
                                        Toast.LENGTH_LONG).show();
                            });
                            return;
                        }

                        // Save report to Firestore
                        saveReportToFirestore(title, description, photoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnSubmitIssue.setEnabled(true);
                            btnSubmitIssue.setText("SUBMIT REPORT");
                            Toast.makeText(StudentReportScreen.this,
                                    "Image upload failed: " + error.getDescription(),
                                    Toast.LENGTH_LONG).show();
                        });
                    }

                    @Override
                    public void onReschedule(String requestId,
                                             ErrorInfo error) {}
                })
                .dispatch();
    }

    private void saveReportToFirestore(String title,
                                       String description,
                                       String photoUrl) {
        String userId = mAuth.getCurrentUser().getUid();

        // ✅ Check if user is logged in
        if (mAuth.getCurrentUser() == null) {
            runOnUiThread(() -> {
                Toast.makeText(this,
                        "User not logged in. Please login again.",
                        Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, LoginScreen.class));
                finish();
            });
            return;
        }

        // Fetch student info first
        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    // ✅ Check if document exists
                    if (!documentSnapshot.exists()) {
                        runOnUiThread(() -> {
                            btnSubmitIssue.setEnabled(true);
                            btnSubmitIssue.setText("SUBMIT REPORT");
                            Toast.makeText(StudentReportScreen.this,
                                    "User data not found.",
                                    Toast.LENGTH_LONG).show();
                        });
                        return;
                    }

                    String studentName = documentSnapshot.getString("name");
                    String studentId = documentSnapshot.getString("studentId");

                    // ✅ Build complete report data
                    Map<String, Object> report = new HashMap<>();
                    report.put("userId", userId);
                    report.put("studentName", studentName);
                    report.put("studentId", studentId);
                    report.put("title", title);
                    report.put("description", description);
                    report.put("photoUrl", photoUrl);
                    report.put("location", "");        // ← can add location field later
                    report.put("status", "Pending");
                    report.put("staffRemarks", "");
                    report.put("createdAt", Timestamp.now());
                    report.put("updatedAt", Timestamp.now());

                    // Save to Firestore
                    db.collection("reports")
                            .add(report)
                            .addOnSuccessListener(documentReference -> {
                                runOnUiThread(() -> {
                                    Toast.makeText(StudentReportScreen.this,
                                            "Report submitted successfully!",
                                            Toast.LENGTH_SHORT).show();

                                    // Navigate to Campus Reports
                                    startActivity(new Intent(
                                            StudentReportScreen.this,
                                            StudentCampusReportsScreen.class));
                                    finish();
                                });
                            })
                            .addOnFailureListener(e -> {
                                runOnUiThread(() -> {
                                    btnSubmitIssue.setEnabled(true);
                                    btnSubmitIssue.setText("SUBMIT REPORT");
                                    Toast.makeText(StudentReportScreen.this,
                                            "Failed to save report: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show();
                                });
                            });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        btnSubmitIssue.setEnabled(true);
                        btnSubmitIssue.setText("SUBMIT REPORT");
                        Toast.makeText(StudentReportScreen.this,
                                "Error fetching user data: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
                });
    }
}