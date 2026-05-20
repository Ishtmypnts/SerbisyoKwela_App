package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class StudentCampusReportsScreen extends AppCompatActivity {

    // UI Elements
    RecyclerView rvReports;
    TextView tvEmpty;
    MaterialButton btnNewReport;
    AutoCompleteTextView actvFilter;
    LinearLayout navHome, navAc, navStudy, navProgress;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Adapter & Data
    ReportAdapter adapter;
    List<ReportModel> allReports = new ArrayList<>();

    // Filter options
    String[] filterOptions = {"All", "Pending", "Resolved"};

    // Pagination variables
    int currentPage = 1;
    final int ITEMS_PER_PAGE = 10;
    List<ReportModel> filteredReports = new ArrayList<>();
    
    // Pagination UI
    LinearLayout layoutPagination;
    MaterialButton btnPrevPage, btnNextPage;
    TextView tvPageInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_campus_reports_screen);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        rvReports = findViewById(R.id.rv_reports);
        tvEmpty = findViewById(R.id.tv_empty);
        btnNewReport = findViewById(R.id.btn_new_report);
        actvFilter = findViewById(R.id.actv_filter);
        navHome = findViewById(R.id.nav_home);
        navAc = findViewById(R.id.nav_ac);
        navStudy = findViewById(R.id.nav_study);
        navProgress = findViewById(R.id.nav_progress);

        // Connect Pagination UI
        layoutPagination = findViewById(R.id.layout_pagination);
        btnPrevPage = findViewById(R.id.btn_prev_page);
        btnNextPage = findViewById(R.id.btn_next_page);
        tvPageInfo = findViewById(R.id.tv_page_info);

        // Setup RecyclerView
        adapter = new ReportAdapter(this, new ArrayList<>(), report -> {
            showReportDetailsModal(report.reportId);
        });
        rvReports.setLayoutManager(new LinearLayoutManager(this));
        rvReports.setAdapter(adapter);

        // Setup Filter Dropdown
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                filterOptions);
        actvFilter.setAdapter(filterAdapter);
        actvFilter.setText("All", false);

        actvFilter.setOnItemClickListener((parent, view, position, id) -> {
            String selected = filterOptions[position];
            filterReports(selected);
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

        // Load reports from Firestore
        loadReports();

        // New Report button
        btnNewReport.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentReportScreen.class));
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

    private void loadReports() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("reports")
                .whereEqualTo("userId", userId)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;

                    allReports.clear();
                    for (var doc : snapshots.getDocuments()) {
                        ReportModel report = doc.toObject(ReportModel.class);
                        if (report != null) {
                            report.reportId = doc.getId();
                            allReports.add(report);
                        }
                    }

                    // Sort locally by createdAt descending
                    allReports.sort((a, b) -> {
                        if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                        if (a.getCreatedAt() == null) return 1;
                        if (b.getCreatedAt() == null) return -1;
                        return b.getCreatedAt().compareTo(a.getCreatedAt());
                    });

                    // Re-apply current filter
                    filterReports(actvFilter.getText().toString());
                });
    }

    private void filterReports(String filter) {
        filteredReports.clear();
        if (filter.equals("All")) {
            filteredReports.addAll(allReports);
        } else {
            for (ReportModel r : allReports) {
                if (r.getStatus() != null && r.getStatus().equalsIgnoreCase(filter)) {
                    filteredReports.add(r);
                }
            }
        }
        
        // Reset pagination
        currentPage = 1;
        displayCurrentPage();
    }

    private void displayCurrentPage() {
        if (filteredReports.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvReports.setVisibility(View.GONE);
            layoutPagination.setVisibility(View.GONE);
            adapter.updateList(new ArrayList<>());
            return;
        }

        tvEmpty.setVisibility(View.GONE);
        rvReports.setVisibility(View.VISIBLE);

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

    private void showReportDetailsModal(String reportId) {
        db.collection("reports").document(reportId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        ReportModel report = documentSnapshot.toObject(ReportModel.class);
                        if (report != null) {
                            report.reportId = documentSnapshot.getId();
                            
                            // Build the modal view programmatically
                            StringBuilder info = new StringBuilder();
                            info.append("Title: ").append(report.getTitle() != null ? report.getTitle() : "N/A").append("\n");
                            info.append("Status: ").append(report.getStatus() != null ? report.getStatus().toUpperCase() : "PENDING").append("\n\n");
                            
                            if (report.getLocation() != null && !report.getLocation().isEmpty()) {
                                info.append("Location: ").append(report.getLocation()).append("\n");
                            }
                            if (report.getDescription() != null && !report.getDescription().isEmpty()) {
                                info.append("Description: ").append(report.getDescription()).append("\n\n");
                            }
                            if (report.getStaffRemarks() != null && !report.getStaffRemarks().isEmpty()) {
                                info.append("Staff Remarks: ").append(report.getStaffRemarks()).append("\n");
                            }

                            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
                            builder.setTitle("Report Details");
                            builder.setMessage(info.toString());
                            
                            if ("Pending".equalsIgnoreCase(report.getStatus())) {
                                builder.setPositiveButton("Cancel Report", (dialog, which) -> {
                                    db.collection("reports").document(report.reportId).delete()
                                            .addOnSuccessListener(aVoid -> {
                                                android.widget.Toast.makeText(this, "Report cancelled and deleted", android.widget.Toast.LENGTH_SHORT).show();
                                                // the snapshot listener will automatically refresh the list
                                            });
                                });
                            }
                            
                            builder.setNegativeButton("Close", (dialog, which) -> dialog.dismiss());
                            
                            androidx.appcompat.app.AlertDialog dialog = builder.create();
                            dialog.show();
                            
                            // Style the cancel button to red if it exists
                            if ("Pending".equalsIgnoreCase(report.getStatus())) {
                                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.RED);
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    android.widget.Toast.makeText(this, "Failed to load report details", android.widget.Toast.LENGTH_SHORT).show();
                });
    }
}