package com.example.serbisyokwela;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // UI Elements
    AutoCompleteTextView actvCourse;
    MaterialCardView cardUploadImage;
    LinearLayout layoutDefault;
    ImageView ivPreview;
    MaterialButton btnProceed, btnSkip;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Selected image
    Uri selectedImageUri = null;

    // Image picker launcher
    ActivityResultLauncher<Intent> imagePickerLauncher;

    // Course list
    String[] courses = {
            "BS Information Technology",
            "BS Computer Science",
            "BS Education",
            "BS Nursing",
            "BS Accountancy",
            "BS Business Administration",
            "BS Civil Engineering",
            "BS Architecture",
            "BS Psychology",
            "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // ← Firebase and Cloudinary removed from here
        // They are now initialized in MyApplication.java

        // Initialize Firebase instances
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        actvCourse = findViewById(R.id.actv_course);
        cardUploadImage = findViewById(R.id.card_upload_image);
        layoutDefault = findViewById(R.id.layout_default);
        ivPreview = findViewById(R.id.iv_preview);
        btnProceed = findViewById(R.id.btn_proceed);
        btnSkip = findViewById(R.id.btn_skip);

        // Setup course dropdown
        ArrayAdapter<String> courseAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                courses
        );
        actvCourse.setAdapter(courseAdapter);

        // Setup image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        selectedImageUri = result.getData().getData();
                        layoutDefault.setVisibility(View.GONE);
                        ivPreview.setVisibility(View.VISIBLE);
                        ivPreview.setImageURI(selectedImageUri);
                    }
                }
        );

        // Card click — open gallery
        cardUploadImage.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        // Proceed button
        btnProceed.setOnClickListener(v -> {
            String course = actvCourse.getText().toString().trim();

            if (course.isEmpty()) {
                Toast.makeText(this,
                        "Please select your course",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (selectedImageUri == null) {
                Toast.makeText(this,
                        "Please upload a profile picture",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            uploadProfilePhoto(course);
        });

        // Skip button
        btnSkip.setOnClickListener(v -> goToHomeScreen());
    }

    private void uploadProfilePhoto(String course) {
        btnProceed.setEnabled(false);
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
                        saveProfileData(course, photoUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnProceed.setEnabled(true);
                            btnProceed.setText("PROCEED");
                            Toast.makeText(MainActivity.this,
                                    "Upload failed: " + error.getDescription(),
                                    Toast.LENGTH_LONG).show();
                        });
                    }

                    @Override
                    public void onReschedule(String requestId,
                                             ErrorInfo error) {}
                })
                .dispatch();
    }

    private void saveProfileData(String course, String photoUrl) {
        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> update = new HashMap<>();
        update.put("course", course);
        update.put("profilePhotoUrl", photoUrl);

        db.collection("users").document(userId)
                .update(update)
                .addOnSuccessListener(aVoid -> {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this,
                                "Profile setup complete!",
                                Toast.LENGTH_SHORT).show();
                        goToHomeScreen();
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        btnProceed.setEnabled(true);
                        btnProceed.setText("PROCEED");
                        Toast.makeText(MainActivity.this,
                                "Failed to save profile: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
                });
    }

    private void goToHomeScreen() {
        Intent intent = new Intent(MainActivity.this,
                StudentHomeScreen.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}