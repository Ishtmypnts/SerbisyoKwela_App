package com.example.serbisyokwela;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageButton;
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
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import android.widget.ImageView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StudentEditProfile extends AppCompatActivity {

    // UI Elements
    ImageButton btnBack;
    ImageView ivProfileEdit;
    MaterialCardView cardProfilePhoto;
    TextInputEditText etName, etStudentId, etEmail, etCourse;
    TextView tvCreatedAt;
    MaterialButton btnSaveChanges;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Selected image URI
    Uri selectedImageUri = null;
    String currentPhotoUrl = "";

    // Image picker launcher
    ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.student_edit_profile);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            android.view.View scrollView = findViewById(R.id.scroll_view);
            if (scrollView != null) {
                scrollView.setPadding(0, 0, 0, imeInsets.bottom);
                if (scrollView instanceof android.widget.ScrollView) {
                    ((android.widget.ScrollView) scrollView).setClipToPadding(false);
                } else if (scrollView instanceof androidx.core.widget.NestedScrollView) {
                    ((androidx.core.widget.NestedScrollView) scrollView).setClipToPadding(false);
                }

                if (imeInsets.bottom > 0) {
                    scrollView.postDelayed(() -> {
                        android.view.View focused = getCurrentFocus();
                        if (focused != null) {
                            int[] viewCoords = new int[2];
                            focused.getLocationOnScreen(viewCoords);
                            int viewBottom = viewCoords[1] + focused.getHeight();
                            int screenBottom = getResources().getDisplayMetrics().heightPixels - imeInsets.bottom;
                            if (viewBottom > screenBottom) {
                                int scrollAmount = viewBottom - screenBottom + 60;
                                if (scrollView instanceof android.widget.ScrollView) {
                                    ((android.widget.ScrollView) scrollView).smoothScrollBy(0, scrollAmount);
                                } else if (scrollView instanceof androidx.core.widget.NestedScrollView) {
                                    ((androidx.core.widget.NestedScrollView) scrollView).smoothScrollBy(0, scrollAmount);
                                }
                            }
                        }
                    }, 100);
                }
            }
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        btnBack = findViewById(R.id.btn_back);
        ivProfileEdit = findViewById(R.id.iv_profile_edit);
        cardProfilePhoto = findViewById(R.id.card_profile_photo);
        etName = findViewById(R.id.et_name);
        etStudentId = findViewById(R.id.et_student_id);
        etEmail = findViewById(R.id.et_email);
        etCourse = findViewById(R.id.et_course);
        tvCreatedAt = findViewById(R.id.tv_created_at);
        btnSaveChanges = findViewById(R.id.btn_save_changes);

        // Load existing profile data
        loadProfileData();

        // Setup image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        selectedImageUri = result.getData().getData();

                        // Show preview immediately
                        Glide.with(this)
                                .load(selectedImageUri)
                                .circleCrop()
                                .into(ivProfileEdit);
                    }
                }
        );

        // Tap profile photo to change
        cardProfilePhoto.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Save changes button
        btnSaveChanges.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String studentId = etStudentId.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String course = etCourse.getText().toString().trim();

            // Validate inputs
            if (name.isEmpty()) {
                etName.setError("Name is required");
                etName.requestFocus();
                return;
            }
            if (studentId.isEmpty()) {
                etStudentId.setError("Student ID is required");
                etStudentId.requestFocus();
                return;
            }
            if (email.isEmpty()) {
                etEmail.setError("Email is required");
                etEmail.requestFocus();
                return;
            }
            if (course.isEmpty()) {
                etCourse.setError("Course is required");
                etCourse.requestFocus();
                return;
            }

            // If new photo selected, upload first then save
            if (selectedImageUri != null) {
                uploadNewPhotoThenSave(name, studentId, email, course);
            } else {
                // No new photo, just save text fields
                saveChangesToFirestore(name, studentId,
                        email, course, currentPhotoUrl);
            }
        });
    }

    private void loadProfileData() {
        // Enforce read-only on Student ID programmatically
        etStudentId.setFocusable(false);
        etStudentId.setClickable(false);
        etStudentId.setLongClickable(false);
        etStudentId.setCursorVisible(false);

        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {

                        // Load name
                        String name = documentSnapshot.getString("name");
                        if (name != null) etName.setText(name);

                        // Load student ID
                        String studentId = documentSnapshot.getString("studentId");
                        if (studentId != null) etStudentId.setText(studentId);

                        // Load email
                        String email = documentSnapshot.getString("email");
                        if (email != null) etEmail.setText(email);

                        // Load course
                        String course = documentSnapshot.getString("course");
                        if (course != null) etCourse.setText(course);

                        // Load joined date
                        Timestamp createdAt = documentSnapshot.getTimestamp("createdAt");
                        if (createdAt != null) {
                            Date date = createdAt.toDate();
                            String formatted = new SimpleDateFormat(
                                    "dd MMMM yyyy 'at' HH:mm:ss 'UTC+8'",
                                    Locale.getDefault()).format(date);
                            tvCreatedAt.setText(formatted);
                        }

                        // Load profile photo
                        String photoUrl = documentSnapshot.getString("profilePhotoUrl");
                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            currentPhotoUrl = photoUrl;
                            Glide.with(this)
                                    .load(photoUrl)
                                    .circleCrop()
                                    .placeholder(R.drawable.student_profile)
                                    .into(ivProfileEdit);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void uploadNewPhotoThenSave(String name, String studentId,
                                        String email, String course) {
        // Show loading state
        btnSaveChanges.setEnabled(false);
        btnSaveChanges.setText("Uploading photo...");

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
                        String newPhotoUrl = (String) resultData.get("secure_url");

                        // Now save everything including new photo URL
                        saveChangesToFirestore(name, studentId,
                                email, course, newPhotoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnSaveChanges.setEnabled(true);
                            btnSaveChanges.setText("Save Changes");
                            Toast.makeText(StudentEditProfile.this,
                                    "Photo upload failed: " + error.getDescription(),
                                    Toast.LENGTH_LONG).show();
                        });
                    }

                    @Override
                    public void onReschedule(String requestId,
                                             ErrorInfo error) {}
                })
                .dispatch();
    }

    private void saveChangesToFirestore(String name, String studentId,
                                        String email, String course,
                                        String photoUrl) {
        // Show loading state
        runOnUiThread(() -> {
            btnSaveChanges.setEnabled(false);
            btnSaveChanges.setText("Saving...");
        });

        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("studentId", studentId);
        updates.put("email", email);
        updates.put("course", course);
        updates.put("profilePhotoUrl", photoUrl);

        db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        Toast.makeText(StudentEditProfile.this,
                                "Profile updated successfully!",
                                Toast.LENGTH_SHORT).show();

                        // Go back to Profile Screen
                        finish();
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        btnSaveChanges.setEnabled(true);
                        btnSaveChanges.setText("Save Changes");
                        Toast.makeText(StudentEditProfile.this,
                                "Failed to save: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
                });
    }
}