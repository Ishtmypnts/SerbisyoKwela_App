package com.example.serbisyokwela;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageButton;
import android.widget.ImageView;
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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StaffEditProfile extends AppCompatActivity {

    // UI Elements
    ImageButton btnBack;
    ImageView ivProfileEdit;
    MaterialCardView cardProfilePhoto;
    TextInputEditText etName, etStaffId, etEmail, etDepartment, etRole;
    TextView tvJoinedAt;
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
        setContentView(R.layout.activity_staff_edit_profile);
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
        etStaffId = findViewById(R.id.et_staff_id);
        etEmail = findViewById(R.id.et_email);
        etDepartment = findViewById(R.id.et_department);
        etRole = findViewById(R.id.et_role);
        tvJoinedAt = findViewById(R.id.tv_joined_at);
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
            String department = etDepartment.getText().toString().trim();
            String role = etRole.getText().toString().trim();
            String email = etEmail.getText().toString().trim();

            // Validate inputs
            if (name.isEmpty()) {
                etName.setError("Name is required");
                etName.requestFocus();
                return;
            }

            // If new photo selected, upload first then save
            if (selectedImageUri != null) {
                uploadNewPhotoThenSave(name, department, role, email);
            } else {
                // No new photo, just save text fields
                saveChangesToFirestore(name, department, role, email, currentPhotoUrl);
            }
        });
    }

    /**
     * Load existing staff profile data from Firestore.
     */
    private void loadProfileData() {
        // Enforce read-only on Staff ID programmatically
        etStaffId.setFocusable(false);
        etStaffId.setClickable(false);
        etStaffId.setLongClickable(false);
        etStaffId.setCursorVisible(false);

        String userId = mAuth.getCurrentUser().getUid();

        // Set email from FirebaseAuth immediately (always available)
        String authEmail = mAuth.getCurrentUser().getEmail();
        if (authEmail != null) {
            etEmail.setText(authEmail);
        }

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {

                        // Load name (editable)
                        String name = documentSnapshot.getString("name");
                        if (name != null && !name.isEmpty()) {
                            etName.setText(name);
                        }

                        // Load staff ID (read-only)
                        String staffId = documentSnapshot.getString("studentId");
                        if (staffId != null && !staffId.isEmpty()) {
                            etStaffId.setText(staffId);
                        }

                        // Load email from Firestore (read-only, overrides Auth fallback)
                        String email = documentSnapshot.getString("email");
                        if (email != null && !email.isEmpty()) {
                            etEmail.setText(email);
                        }

                        // Load department (editable)
                        String department = documentSnapshot.getString("department");
                        if (department != null && !department.isEmpty()) {
                            etDepartment.setText(department);
                        }

                        // Load position/role (editable)
                        // Check "position" field first, then fall back to "role"
                        // Note: "role" stores "staff" from registration, not the job title
                        String position = documentSnapshot.getString("position");
                        if (position != null && !position.isEmpty()) {
                            etRole.setText(position);
                        } else {
                            String role = documentSnapshot.getString("role");
                            // Only show role if it's NOT the system role value
                            if (role != null && !role.equals("staff") && !role.isEmpty()) {
                                etRole.setText(role);
                            }
                        }

                        // Load joined date
                        Timestamp createdAt = documentSnapshot.getTimestamp("createdAt");
                        if (createdAt != null) {
                            Date date = createdAt.toDate();
                            String formatted = new SimpleDateFormat(
                                    "MMMM dd, yyyy",
                                    Locale.getDefault()).format(date);
                            tvJoinedAt.setText("Joined at: " + formatted);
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

    /**
     * Upload new photo to Cloudinary, then save all fields.
     */
    private void uploadNewPhotoThenSave(String name, String department,
                                         String role, String email) {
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
                        saveChangesToFirestore(name, department, role, email, newPhotoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnSaveChanges.setEnabled(true);
                            btnSaveChanges.setText("Save Changes");
                            Toast.makeText(StaffEditProfile.this,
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

    /**
     * Save profile changes to Firestore.
     */
    private void saveChangesToFirestore(String name, String department,
                                        String role, String email, String photoUrl) {
        runOnUiThread(() -> {
            btnSaveChanges.setEnabled(false);
            btnSaveChanges.setText("Saving...");
        });

        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("department", department);
        updates.put("position", role);  // Save as "position", not "role" (role stores system value "staff")
        updates.put("email", email);
        updates.put("profilePhotoUrl", photoUrl);

        db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        Toast.makeText(StaffEditProfile.this,
                                "Profile updated successfully!",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        btnSaveChanges.setEnabled(true);
                        btnSaveChanges.setText("Save Changes");
                        Toast.makeText(StaffEditProfile.this,
                                "Failed to save: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
                });
    }
}
