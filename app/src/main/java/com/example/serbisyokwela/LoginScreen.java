package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginScreen extends AppCompatActivity {

    // UI Elements
    TextInputEditText etEmail, etPassword;
    MaterialButton btnLogin;
    MaterialButtonToggleGroup toggleGroupRole;
    TextView tvRegister;

    // Firebase


    FirebaseAuth mAuth;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login_screen);

        // Setup Window Insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            if (v != null) {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            }
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        toggleGroupRole = findViewById(R.id.toggle_group_role);
        tvRegister = findViewById(R.id.tv_register);

        // Toggle Visual Logic
        MaterialButton btnRoleStudent = findViewById(R.id.btn_role_student);
        MaterialButton btnRoleStaff = findViewById(R.id.btn_role_staff);

        toggleGroupRole.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btn_role_student) {
                    // Student selected
                    btnRoleStudent.setBackgroundColor(
                            getResources().getColor(R.color.black, getTheme()));
                    btnRoleStudent.setTextColor(
                            getResources().getColor(R.color.white, getTheme()));
                    btnRoleStaff.setBackgroundColor(
                            getResources().getColor(android.R.color.transparent, getTheme()));
                    btnRoleStaff.setTextColor(
                            getResources().getColor(R.color.black, getTheme()));

                } else if (checkedId == R.id.btn_role_staff) {
                    // Staff selected
                    btnRoleStaff.setBackgroundColor(
                            getResources().getColor(R.color.black, getTheme()));
                    btnRoleStaff.setTextColor(
                            getResources().getColor(R.color.white, getTheme()));
                    btnRoleStudent.setBackgroundColor(
                            getResources().getColor(android.R.color.transparent, getTheme()));
                    btnRoleStudent.setTextColor(
                            getResources().getColor(R.color.black, getTheme()));
                }
            }
        });

// Set default visual state — Student selected on launch
        btnRoleStudent.setBackgroundColor(
                getResources().getColor(R.color.black, getTheme()));
        btnRoleStudent.setTextColor(
                getResources().getColor(R.color.white, getTheme()));

        // Login Button Click
        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            // Get selected role from toggle
            String selectedRole;
            int checkedId = toggleGroupRole.getCheckedButtonId();
            if (checkedId == R.id.btn_role_student) {
                selectedRole = "student";
            } else {
                selectedRole = "staff";
            }

            // Validate inputs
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

            // Proceed to login
            loginUser(email, password, selectedRole);
        });

        // Navigate to Register Screen
        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginScreen.this, RegisterScreen.class);
            startActivity(intent);
        });

        // Navigate to Forgot Password Screen
        TextView tvForgotPassword = findViewById(R.id.tv_forgot_password);
        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginScreen.this, ForgotPass.class);
            intent.putExtra("email", etEmail.getText().toString().trim());
            startActivity(intent);
        });
    }

    private void loginUser(String email, String password, String selectedRole) {

        // Show loading state
        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        // Sign in with Firebase Auth
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {

                        // Get logged in user's ID
                        String userId = mAuth.getCurrentUser().getUid();

                        // Check role from Firestore
                        checkUserRole(userId, selectedRole);

                    } else {
                        // Login failed
                        btnLogin.setEnabled(true);
                        btnLogin.setText("LOGIN");
                        Toast.makeText(LoginScreen.this,
                                "Login failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void checkUserRole(String userId, String selectedRole) {

        // Fetch user document from Firestore
        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {
                        String roleInDatabase = documentSnapshot.getString("role");

                        // Check if selected role matches the role saved in database
                        if (roleInDatabase != null && roleInDatabase.equals(selectedRole)) {

                            // Role matches — navigate to correct screen
                            if (selectedRole.equals("student")) {
                                Toast.makeText(LoginScreen.this,
                                        "Welcome back!", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(LoginScreen.this,
                                        StudentHomeScreen.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);

                            } else {
                                // Staff — check if setup is complete
                                Boolean isSetupComplete = documentSnapshot.getBoolean("isSetupComplete");

                                if (isSetupComplete != null && isSetupComplete) {
                                    // Setup done — go to Dashboard
                                    Toast.makeText(LoginScreen.this,
                                            "Welcome back, Admin!", Toast.LENGTH_SHORT).show();
                                    Intent staffIntent = new Intent(LoginScreen.this,
                                            StaffDashboard.class);
                                    staffIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(staffIntent);
                                } else {
                                    // First-time staff — go to Setup
                                    Toast.makeText(LoginScreen.this,
                                            "Let's set up your profile!", Toast.LENGTH_SHORT).show();
                                    Intent setupIntent = new Intent(LoginScreen.this,
                                            StaffSetUp.class);
                                    setupIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(setupIntent);
                                }
                            }

                        } else {
                            // Wrong role selected
                            mAuth.signOut();
                            btnLogin.setEnabled(true);
                            btnLogin.setText("LOGIN");
                            Toast.makeText(LoginScreen.this,
                                    "Wrong role selected. Please select the correct role.",
                                    Toast.LENGTH_LONG).show();
                        }

                    } else {
                        // User document not found
                        mAuth.signOut();
                        btnLogin.setEnabled(true);
                        btnLogin.setText("LOGIN");
                        Toast.makeText(LoginScreen.this,
                                "Account not found. Please register first.",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    mAuth.signOut();
                    btnLogin.setEnabled(true);
                    btnLogin.setText("LOGIN");
                    Toast.makeText(LoginScreen.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}