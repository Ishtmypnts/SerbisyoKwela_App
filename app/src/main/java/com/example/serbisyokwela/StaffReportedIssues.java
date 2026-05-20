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

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class StaffReportedIssues extends AppCompatActivity {

    private static final String TAG = "StaffReportedIssues";

    // UI Elements
    RecyclerView rvStaffReports;
    TextView tvEmptyReports;
    com.google.android.material.tabs.TabLayout tabLayout;
    LinearLayout navDashboard, navRequests, navReports, navProfile;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Adapter & Data
    StaffReportAdapter adapter;
    List<ReportModel> allReports = new ArrayList<>();

    // Pagination variables
    int currentPage = 1;
    final int ITEMS_PER_PAGE = 10;
    List<ReportModel> filteredReports = new ArrayList<>();

    // Pagination UI
    LinearLayout layoutPagination;
    com.google.android.material.button.MaterialButton btnPrevPage, btnNextPage;
    TextView tvPageInfo;

    // Current selected tab
    String currentFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_reported_issues);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        rvStaffReports = findViewById(R.id.rv_staff_reports);
        tvEmptyReports = findViewById(R.id.tv_empty_reports);
        tabLayout = findViewById(R.id.tab_layout);
        navDashboard = findViewById(R.id.nav_dashboard);
        navRequests = findViewById(R.id.nav_requests);
        navReports = findViewById(R.id.nav_reports);
        navProfile = findViewById(R.id.nav_profile);

        // Connect Pagination UI
        layoutPagination = findViewById(R.id.layout_pagination);
        btnPrevPage = findViewById(R.id.btn_prev_page);
        btnNextPage = findViewById(R.id.btn_next_page);
        tvPageInfo = findViewById(R.id.tv_page_info);

        // Setup RecyclerView
        adapter = new StaffReportAdapter(this, new ArrayList<>());
        rvStaffReports.setLayoutManager(new LinearLayoutManager(this));
        rvStaffReports.setAdapter(adapter);

        // Load all reports
        loadAllReports();

        // Tab filter listeners
        tabLayout.addOnTabSelectedListener(new com.google.android.material.tabs.TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(com.google.android.material.tabs.TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        currentFilter = "All";
                        break;
                    case 1:
                        currentFilter = "Open";
                        break;
                    case 2:
                        currentFilter = "Resolved";
                        break;
                }
                applyFilter(currentFilter);
            }

            @Override
            public void onTabUnselected(com.google.android.material.tabs.TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(com.google.android.material.tabs.TabLayout.Tab tab) {}
        });

        // Pagination listeners
        btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                displayCurrentPage();
            }
        });

        btnNextPage.setOnClickListener(v -> {
            int maxPage = (int) Math.ceil((double) filteredReports.size() / ITEMS_PER_PAGE);
            if (currentPage < maxPage) {
                currentPage++;
                displayCurrentPage();
            }
        });

        // Back arrow
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
        findViewById(R.id.card_header_profile).setOnClickListener(v -> {
            startActivity(new Intent(this, StaffProfile.class));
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
            // Already here
        });

        navProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffProfile.class));
            finish();
        });

        loadHeaderProfileImage();
    }

    private void loadHeaderProfileImage() {
        android.widget.ImageView ivHeaderProfile = findViewById(R.id.iv_header_profile);
        if (ivHeaderProfile == null) return;
        
        com.google.firebase.auth.FirebaseAuth mAuth = com.google.firebase.auth.FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() != null) {
            String userId = mAuth.getCurrentUser().getUid();
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(userId)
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
     * Load ALL reports from Firestore (across all students) using a real-time listener.
     */
    private void loadAllReports() {
        db.collection("reports")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed.", e);
                        return;
                    }
                    if (snapshots == null) return;

                    allReports.clear();
                    for (var doc : snapshots.getDocuments()) {
                        ReportModel report = doc.toObject(ReportModel.class);
                        if (report != null) {
                            report.reportId = doc.getId();
                            allReports.add(report);
                        }
                    }

                    // Sort by date — latest first
                    allReports.sort((a, b) -> {
                        if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                        if (a.getCreatedAt() == null) return 1;
                        if (b.getCreatedAt() == null) return -1;
                        return b.getCreatedAt().compareTo(a.getCreatedAt());
                    });

                    // Apply current filter
                    applyFilter(currentFilter);
                });
    }

    /**
     * Filter and display reports based on selected status.
     */
    private void applyFilter(String status) {
        filteredReports.clear();

        if (status.equals("All")) {
            filteredReports.addAll(allReports);
        } else {
            for (ReportModel report : allReports) {
                String reportStatus = report.getStatus();
                if (reportStatus != null) {
                    if (status.equals("Open") && (reportStatus.equalsIgnoreCase("Pending") || reportStatus.equalsIgnoreCase("Open"))) {
                        filteredReports.add(report);
                    } else if (reportStatus.equalsIgnoreCase(status)) {
                        filteredReports.add(report);
                    }
                }
            }
        }

        // Reset pagination
        currentPage = 1;
        displayCurrentPage();
    }

    private void displayCurrentPage() {
        // Update UI
        if (filteredReports.isEmpty()) {
            tvEmptyReports.setVisibility(View.VISIBLE);
            rvStaffReports.setVisibility(View.GONE);
            layoutPagination.setVisibility(View.GONE);
            adapter.updateList(new ArrayList<>());
            return;
        }

        tvEmptyReports.setVisibility(View.GONE);
        rvStaffReports.setVisibility(View.VISIBLE);

        int maxPage = (int) Math.ceil((double) filteredReports.size() / ITEMS_PER_PAGE);
        int startIndex = (currentPage - 1) * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, filteredReports.size());

        List<ReportModel> pageItems = filteredReports.subList(startIndex, endIndex);
        adapter.updateList(pageItems);

        // Update Pagination UI
        if (filteredReports.size() > ITEMS_PER_PAGE) {
            layoutPagination.setVisibility(View.VISIBLE);
            tvPageInfo.setText("Page " + currentPage + " of " + maxPage);
            btnPrevPage.setEnabled(currentPage > 1);
            btnNextPage.setEnabled(currentPage < maxPage);
        } else {
            layoutPagination.setVisibility(View.GONE);
        }
    }
}
