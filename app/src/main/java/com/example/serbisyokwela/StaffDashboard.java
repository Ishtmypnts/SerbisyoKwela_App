package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class StaffDashboard extends AppCompatActivity {

    private static final String TAG = "StaffDashboard";

    // UI Elements
    TextView tvWelcomeAdmin, tvActiveRequestsCount, tvReportsFiledCount;
    TextView tvEmptyPending, tvViewAll;
    MaterialCardView cardViewRequests, cardViewReports;
    LinearLayout navDashboard, navRequests, navReports, navProfile;
    RecyclerView rvPendingRequests;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Adapter
    PendingRequestAdapter pendingAdapter;
    List<RequestModel> pendingList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_dashboard);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        tvWelcomeAdmin = findViewById(R.id.tv_welcome_admin);
        tvActiveRequestsCount = findViewById(R.id.tv_active_requests_count);
        tvReportsFiledCount = findViewById(R.id.tv_reports_filed_count);
        tvEmptyPending = findViewById(R.id.tv_empty_pending);
        tvViewAll = findViewById(R.id.tv_view_all);
        cardViewRequests = findViewById(R.id.card_view_requests);
        cardViewReports = findViewById(R.id.card_view_reports);
        rvPendingRequests = findViewById(R.id.rv_pending_requests);
        navDashboard = findViewById(R.id.nav_dashboard);
        navRequests = findViewById(R.id.nav_requests);
        navReports = findViewById(R.id.nav_reports);
        navProfile = findViewById(R.id.nav_profile);

        // Setup RecyclerView
        pendingAdapter = new PendingRequestAdapter(this, pendingList);
        rvPendingRequests.setLayoutManager(new LinearLayoutManager(this));
        rvPendingRequests.setAdapter(pendingAdapter);

        // Load data
        loadStaffName();
        loadDashboardCounts();
        loadPendingRequests();

        // Quick Actions
        cardViewRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffManageRequests.class));
        });

        cardViewReports.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffReportedIssues.class));
        });

        // View All — navigates to full request list
        tvViewAll.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffManageRequests.class));
        });

        // Bottom Navigation
        navDashboard.setOnClickListener(v -> {
            // Already on Dashboard
        });

        navRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffManageRequests.class));
        });

        navReports.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffReportedIssues.class));
        });

        navProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffProfile.class));
        });

        // Header profile icon
        findViewById(R.id.card_header_profile).setOnClickListener(v -> {
            startActivity(new Intent(this, StaffProfile.class));
        });

        loadHeaderProfileImage();
    }

    private void loadHeaderProfileImage() {
        android.widget.ImageView ivHeaderProfile = findViewById(R.id.iv_header_profile);
        if (ivHeaderProfile == null) return;
        
        if (mAuth.getCurrentUser() != null) {
            String userId = mAuth.getCurrentUser().getUid();
            db.collection("users").document(userId)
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
     * Load the staff member's name from Firestore and update the welcome text.
     */
    private void loadStaffName() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        if (name != null && !name.isEmpty()) {
                            String firstName = name.split(" ")[0];
                            tvWelcomeAdmin.setText("Welcome, " + firstName + "!");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load staff name", e);
                    tvWelcomeAdmin.setText("Welcome, Admin!");
                });
    }

    /**
     * Load dashboard counts:
     * - Active Requests: count of all requests with status "Pending" or "Approved"
     * - Reports Filed: total count of all reports
     */
    private void loadDashboardCounts() {

        // Count Active Requests (Pending status)
        db.collection("requests")
                .whereEqualTo("status", "Pending")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int activeCount = querySnapshot.size();
                    tvActiveRequestsCount.setText(String.valueOf(activeCount));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to count active requests", e);
                    tvActiveRequestsCount.setText("--");
                });

        // Count Reports Filed
        db.collection("reports")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int reportCount = querySnapshot.size();
                    // Format with leading zero if < 10
                    String formatted = reportCount < 10
                            ? "0" + reportCount
                            : String.valueOf(reportCount);
                    tvReportsFiledCount.setText(formatted);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to count reports", e);
                    tvReportsFiledCount.setText("--");
                });
    }

    /**
     * Load recent pending requests from Firestore.
     * Shows the 5 most recent pending requests across all students.
     */
    private void loadPendingRequests() {
        pendingList.clear();

        db.collection("requests")
                .whereEqualTo("status", "Pending")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (var doc : task.getResult().getDocuments()) {
                            RequestModel request = doc.toObject(RequestModel.class);
                            if (request != null) {
                                request.requestId = doc.getId();
                                pendingList.add(request);
                            }
                        }

                        // Sort by date — latest first
                        pendingList.sort((a, b) -> {
                            if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                            if (a.getCreatedAt() == null) return 1;
                            if (b.getCreatedAt() == null) return -1;
                            return b.getCreatedAt().compareTo(a.getCreatedAt());
                        });

                        // Limit to 5 items on the dashboard
                        if (pendingList.size() > 5) {
                            pendingList = new ArrayList<>(pendingList.subList(0, 5));
                        }

                        updatePendingUI();
                    } else {
                        Log.e(TAG, "Failed to load pending requests");
                        updatePendingUI();
                    }
                });
    }

    /**
     * Update the pending requests section — show empty state or RecyclerView.
     */
    private void updatePendingUI() {
        if (pendingList.isEmpty()) {
            tvEmptyPending.setVisibility(View.VISIBLE);
            rvPendingRequests.setVisibility(View.GONE);
        } else {
            tvEmptyPending.setVisibility(View.GONE);
            rvPendingRequests.setVisibility(View.VISIBLE);
        }
        pendingAdapter.updateList(pendingList);
    }
}
