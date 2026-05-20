package com.example.serbisyokwela;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

public class RegisterScreen extends AppCompatActivity {

    // UI Elements
    TextInputEditText etFullName, etStudentId, etEmail, etPassword;
    TextInputLayout tilStudentId;  // ← to change hint dynamically
    MaterialButton btnRegister;
    MaterialButtonToggleGroup toggleGroupRole;
    TextView tvLogin;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Track current role
    String currentRole = "student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBarsAndIme = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBarsAndIme.left, systemBarsAndIme.top, systemBarsAndIme.right, systemBarsAndIme.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI elements
        etFullName = findViewById(R.id.et_fullname);
        etStudentId = findViewById(R.id.et_student_id);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnRegister = findViewById(R.id.btn_register);
        toggleGroupRole = findViewById(R.id.toggle_group_role);
        tvLogin = findViewById(R.id.tv_login);

        // Get the TextInputLayout parent of et_student_id
        tilStudentId = (TextInputLayout) etStudentId.getParent().getParent();

        // Toggle role listener
        toggleGroupRole.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btn_role_student) {
                    currentRole = "student";

                    // Change field back to Student ID
                    tilStudentId.setHint("Student ID");
                    etStudentId.setHint(null);
                    etStudentId.setText("");

                } else if (checkedId == R.id.btn_role_staff) {
                    currentRole = "staff";

                    // Change field to Staff ID
                    tilStudentId.setHint("Staff ID");
                    etStudentId.setHint(null);
                    etStudentId.setText("");
                }
            }
        });

        // Register Button Click
        btnRegister.setOnClickListener(v -> {
            String fullName = etFullName.getText().toString().trim();
            String idNumber = etStudentId.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            // Validate inputs
            if (fullName.isEmpty()) {
                etFullName.setError("Full name is required");
                etFullName.requestFocus();
                return;
            }
            if (idNumber.isEmpty()) {
                if (currentRole.equals("student")) {
                    etStudentId.setError("Student ID is required");
                } else {
                    etStudentId.setError("Staff ID is required");
                }
                etStudentId.requestFocus();
                return;
            }
            if (email.isEmpty()) {
                etEmail.setError("Email is required");
                etEmail.requestFocus();
                return;
            }
            if (password.isEmpty()) {
                etPassword.setError("Password is required");
                etPassword.requestFocus();
                return;
            }
            if (password.length() < 6) {
                etPassword.setError("Password must be at least 6 characters");
                etPassword.requestFocus();
                return;
            }

            // Register user
            registerUser(fullName, idNumber, email, password, currentRole);
        });

        // Navigate to Login Screen
        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterScreen.this, LoginScreen.class);
            startActivity(intent);
            finish();
        });
    }

    private void registerUser(String fullName, String idNumber,
                              String email, String password, String role) {
        // Show loading
        btnRegister.setEnabled(false);
        btnRegister.setText("Creating Account...");

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String userId = mAuth.getCurrentUser().getUid();

                        if (role.equals("student")) {
                            saveStudentToFirestore(userId, fullName,
                                    idNumber, email);
                        } else {
                            saveStaffToFirestore(userId, fullName,
                                    idNumber, email);
                        }
                    } else {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");
                        Toast.makeText(RegisterScreen.this,
                                "Registration failed: " +
                                        task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveStudentToFirestore(String userId, String fullName,
                                        String studentId, String email) {
        Map<String, Object> user = new HashMap<>();
        user.put("name", fullName);
        user.put("studentId", studentId);
        user.put("email", email);
        user.put("role", "student");
        user.put("course", "");
        user.put("profilePhotoUrl", "");
        user.put("createdAt", Timestamp.now());

        // Save to users collection
        db.collection("users").document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(RegisterScreen.this,
                            "Account created successfully!",
                            Toast.LENGTH_SHORT).show();

                    // Go to Profile Setup Screen
                    Intent intent = new Intent(RegisterScreen.this,
                            MainActivity.class);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    btnRegister.setText("Create Account");
                    Toast.makeText(RegisterScreen.this,
                            "Failed to save data: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void saveStaffToFirestore(String userId, String fullName,
                                      String staffId, String email) {
        Map<String, Object> staff = new HashMap<>();
        staff.put("name", fullName);
        staff.put("studentId", staffId); // The app uses "studentId" for both roles' IDs
        staff.put("email", email);
        staff.put("role", "staff");
        staff.put("department", "");
        staff.put("position", "");
        staff.put("profilePhotoUrl", "");
        staff.put("isSetupComplete", false);
        staff.put("createdAt", Timestamp.now());

        // Save to users collection
        db.collection("users").document(userId)
                .set(staff)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(RegisterScreen.this,
                            "Staff account created successfully!",
                            Toast.LENGTH_SHORT).show();

                    // Go to Staff Setup Screen
                    Intent intent = new Intent(RegisterScreen.this,
                            StaffSetUp.class);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    btnRegister.setText("Create Account");
                    Toast.makeText(RegisterScreen.this,
                            "Failed to save staff data: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}