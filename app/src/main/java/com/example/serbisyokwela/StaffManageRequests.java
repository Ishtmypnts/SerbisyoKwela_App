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

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class StaffManageRequests extends AppCompatActivity {

    private static final String TAG = "StaffManageRequests";

    // UI Elements
    TabLayout tabLayout;
    RecyclerView rvManageRequests;
    TextView tvEmpty;
    LinearLayout navDashboard, navRequests, navReports, navProfile;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Adapter & Data
    StaffManageRequestAdapter adapter;
    List<RequestModel> allRequests = new ArrayList<>();

    // Pagination variables
    int currentPage = 1;
    final int ITEMS_PER_PAGE = 10;
    List<RequestModel> filteredRequests = new ArrayList<>();

    // Pagination UI
    LinearLayout layoutPagination;
    com.google.android.material.button.MaterialButton btnPrevPage, btnNextPage;
    TextView tvPageInfo;

    // Current selected tab
    String currentFilter = "Pending";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_manage_requests);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        tabLayout = findViewById(R.id.tab_layout);
        rvManageRequests = findViewById(R.id.rv_manage_requests);
        tvEmpty = findViewById(R.id.tv_empty);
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
        adapter = new StaffManageRequestAdapter(this, new ArrayList<>(), currentFilter);
        rvManageRequests.setLayoutManager(new LinearLayoutManager(this));
        rvManageRequests.setAdapter(adapter);

        // Load all requests from Firestore
        loadAllRequests();

        // Tab selection listener
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        currentFilter = "Pending";
                        break;
                    case 1:
                        currentFilter = "Approved";
                        break;
                    case 2:
                        currentFilter = "Rejected";
                        break;
                }
                applyFilter(currentFilter);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Pagination listeners
        btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                displayCurrentPage();
            }
        });

        btnNextPage.setOnClickListener(v -> {
            int maxPage = (int) Math.ceil((double) filteredRequests.size() / ITEMS_PER_PAGE);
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
            // Already here
        });

        navReports.setOnClickListener(v -> {
            startActivity(new Intent(this, StaffReportedIssues.class));
            finish();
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
     * Load ALL requests from Firestore (across all students) using a real-time listener.
     */
    private void loadAllRequests() {
        db.collection("requests")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed.", e);
                        return;
                    }
                    if (snapshots == null) return;

                    allRequests.clear();
                    for (var doc : snapshots.getDocuments()) {
                        RequestModel request = doc.toObject(RequestModel.class);
                        if (request != null) {
                            request.requestId = doc.getId();
                            allRequests.add(request);
                        }
                    }

                    // Sort by date — latest first
                    allRequests.sort((a, b) -> {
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
     * Filter the master list by status and update the RecyclerView.
     */
    private void applyFilter(String status) {
        filteredRequests.clear();

        for (RequestModel r : allRequests) {
            if (r.getStatus() != null && r.getStatus().equals(status)) {
                filteredRequests.add(r);
            }
        }
        
        // Reset pagination
        currentPage = 1;
        displayCurrentPage();
    }

    private void displayCurrentPage() {
        if (filteredRequests.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvManageRequests.setVisibility(View.GONE);
            layoutPagination.setVisibility(View.GONE);
            tvEmpty.setText("No " + currentFilter.toLowerCase() + " requests.");
            adapter.updateList(new ArrayList<>(), currentFilter);
            return;
        }

        tvEmpty.setVisibility(View.GONE);
        rvManageRequests.setVisibility(View.VISIBLE);

        int maxPage = (int) Math.ceil((double) filteredRequests.size() / ITEMS_PER_PAGE);
        int startIndex = (currentPage - 1) * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, filteredRequests.size());

        List<RequestModel> pageItems = filteredRequests.subList(startIndex, endIndex);
        adapter.updateList(pageItems, currentFilter);

        // Update Pagination UI
        if (filteredRequests.size() > ITEMS_PER_PAGE) {
            layoutPagination.setVisibility(View.VISIBLE);
            tvPageInfo.setText("Page " + currentPage + " of " + maxPage);
            btnPrevPage.setEnabled(currentPage > 1);
            btnNextPage.setEnabled(currentPage < maxPage);
        } else {
            layoutPagination.setVisibility(View.GONE);
        }
    }
}
