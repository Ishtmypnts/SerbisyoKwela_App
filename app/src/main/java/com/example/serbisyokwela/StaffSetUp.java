package com.example.serbisyokwela;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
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

public class StaffSetUp extends AppCompatActivity {

    // UI Elements
    Spinner spinnerDepartment;
    MaterialCardView cardUploadPhoto, cardPhotoPreview;
    ImageView ivPhotoPreview, ivCameraIcon;
    TextView tvUploadLabel;
    MaterialButton btnProceed, btnSkip;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Selected image
    Uri selectedImageUri = null;
    ActivityResultLauncher<Intent> imagePickerLauncher;

    // Department options
    String[] departments = {
            "Select Department",
            "Registrar Office",
            "Student Affairs Office",
            "Guidance Office",
            "Accounting Office",
            "Library",
            "IT Department",
            "Human Resources",
            "Academic Affairs",
            "Admissions Office",
            "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_set_up);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        spinnerDepartment = findViewById(R.id.spinner_department);
        cardUploadPhoto = findViewById(R.id.card_upload_photo);
        cardPhotoPreview = findViewById(R.id.card_photo_preview);
        ivPhotoPreview = findViewById(R.id.iv_photo_preview);
        ivCameraIcon = findViewById(R.id.iv_camera_icon);
        tvUploadLabel = findViewById(R.id.tv_upload_label);
        btnProceed = findViewById(R.id.btn_proceed);
        btnSkip = findViewById(R.id.btn_skip);

        // Setup Department Spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                departments);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDepartment.setAdapter(adapter);

        // Setup Image Picker
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        selectedImageUri = result.getData().getData();

                        // Show the preview, hide the camera placeholder
                        cardPhotoPreview.setVisibility(View.VISIBLE);
                        ivCameraIcon.setVisibility(View.GONE);
                        tvUploadLabel.setText("Tap to change photo");

                        Glide.with(this)
                                .load(selectedImageUri)
                                .circleCrop()
                                .into(ivPhotoPreview);
                    }
                }
        );

        // Tap to upload photo
        cardUploadPhoto.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        // Proceed button
        btnProceed.setOnClickListener(v -> {
            String selectedDept = spinnerDepartment.getSelectedItem().toString();

            // Validate department selection
            if (selectedDept.equals("Select Department")) {
                Toast.makeText(this,
                        "Please select a department.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // If photo selected, upload first then save
            if (selectedImageUri != null) {
                uploadPhotoThenSave(selectedDept);
            } else {
                saveStaffSetup(selectedDept, "");
            }
        });

        // Skip button — go straight to dashboard
        btnSkip.setOnClickListener(v -> {
            navigateToDashboard();
        });
    }

    /**
     * Upload profile photo to Cloudinary, then save setup data.
     */
    private void uploadPhotoThenSave(String department) {
        btnProceed.setEnabled(false);
        btnSkip.setEnabled(false);
        btnProceed.setText("Uploading...");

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
                        String photoUrl = (String) resultData.get("secure_url");
                        saveStaffSetup(department, photoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnProceed.setEnabled(true);
                            btnSkip.setEnabled(true);
                            btnProceed.setText("Proceed");
                            Toast.makeText(StaffSetUp.this,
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
     * Save department and profile photo URL to Firestore, then navigate.
     */
    private void saveStaffSetup(String department, String photoUrl) {
        runOnUiThread(() -> {
            btnProceed.setEnabled(false);
            btnSkip.setEnabled(false);
            btnProceed.setText("Setting up...");
        });

        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> updates = new HashMap<>();
        updates.put("department", department);
        updates.put("isSetupComplete", true);

        if (photoUrl != null && !photoUrl.isEmpty()) {
            updates.put("profilePhotoUrl", photoUrl);
        }

        db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        Toast.makeText(StaffSetUp.this,
                                "Profile setup complete!",
                                Toast.LENGTH_SHORT).show();
                        navigateToDashboard();
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        btnProceed.setEnabled(true);
                        btnSkip.setEnabled(true);
                        btnProceed.setText("Proceed");
                        Toast.makeText(StaffSetUp.this,
                                "Failed to save: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
                });
    }

    /**
     * Navigate to StaffDashboard and clear the back stack.
     */
    private void navigateToDashboard() {
        Intent intent = new Intent(StaffSetUp.this, StaffDashboard.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
