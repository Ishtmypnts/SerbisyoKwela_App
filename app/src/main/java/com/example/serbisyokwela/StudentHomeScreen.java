package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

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
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class StudentHomeScreen extends AppCompatActivity {

    // UI Elements
    TextView tvWelcome, tvEmptyStatus;
    MaterialCardView cardRequestDocument, cardReportIssue;
    LinearLayout navHome, navAc, navStudy, navProgress;
    RecyclerView rvRecentStatus;
    View viewUnreadBadge;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;
    com.google.firebase.firestore.ListenerRegistration notificationListener;

    // Adapter
    RecentStatusAdapter statusAdapter;
    List<RecentStatusModel> statusList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_home_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        tvWelcome = findViewById(R.id.tv_welcome);
        tvEmptyStatus = findViewById(R.id.tv_empty_status);
        cardRequestDocument = findViewById(R.id.card_request_document);
        cardReportIssue = findViewById(R.id.card_report_issue);
        rvRecentStatus = findViewById(R.id.rv_recent_status);
        navHome = findViewById(R.id.nav_home);
        navAc = findViewById(R.id.nav_ac);
        navStudy = findViewById(R.id.nav_study);
        navProgress = findViewById(R.id.nav_progress);
        viewUnreadBadge = findViewById(R.id.view_unread_badge);

        // Setup RecyclerView
        statusAdapter = new RecentStatusAdapter(this, statusList, item -> {
            if (item.getType().equals("Request")) {
                showRequestDetailsModal(item.getId());
            } else {
                showReportDetailsModal(item.getId());
            }
        });
        rvRecentStatus.setLayoutManager(new LinearLayoutManager(this));
        rvRecentStatus.setAdapter(statusAdapter);

        // Load data
        loadStudentName();
        loadRecentStatus();
        checkUnreadNotifications();

        // Quick Action — Request Document
        cardRequestDocument.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentRequestScreen.class));
        });

        // Quick Action — Report Issue
        cardReportIssue.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentReportScreen.class));
        });

        // Quick Action — Notifications
        findViewById(R.id.card_notifications).setOnClickListener(v -> {
            startActivity(new Intent(this, StudentNotificationsScreen.class));
        });

        // Bottom Navigation
        navHome.setOnClickListener(v -> {
            // Already on Home
        });
        navAc.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentMyRequestsScreen.class));
        });
        navStudy.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentCampusReportsScreen.class));
        });
        navProgress.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentProfile.class));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notificationListener != null) {
            notificationListener.remove();
        }
    }

    private void checkUnreadNotifications() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        notificationListener = db.collection("notifications")
                .whereEqualTo("userId", userId)
                .whereEqualTo("read", false)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        return;
                    }
                    if (snapshots != null && !snapshots.isEmpty()) {
                        // There are unread notifications
                        viewUnreadBadge.setVisibility(View.VISIBLE);
                    } else {
                        // No unread notifications
                        viewUnreadBadge.setVisibility(View.GONE);
                    }
                });
    }

    private void loadStudentName() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        if (name != null && !name.isEmpty()) {
                            String firstName = name.split(" ")[0];
                            tvWelcome.setText("Welcome back,\n" + firstName + "!");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    tvWelcome.setText("Welcome back,\nStudent!");
                });
    }

    private void loadRecentStatus() {
        String userId = mAuth.getCurrentUser().getUid();
        statusList.clear();

        // Counter to track both queries finishing
        final int[] completedQueries = {0};

        // Load requests
        db.collection("requests")
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (var doc : task.getResult().getDocuments()) {
                            String documentType = doc.getString("documentType");
                            String status = doc.getString("status");
                            com.google.firebase.Timestamp createdAt = doc.getTimestamp("createdAt");
                            if (documentType != null && status != null) {
                                statusList.add(new RecentStatusModel(
                                        doc.getId(), documentType, status, "Request", createdAt));
                            }
                        }
                    }

                    completedQueries[0]++;
                    if (completedQueries[0] == 2) {
                        finalizeAndDisplayStatusList();
                    }
                });

        // Load reports
        db.collection("reports")
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (var doc : task.getResult().getDocuments()) {
                            String title = doc.getString("title");
                            String status = doc.getString("status");
                            com.google.firebase.Timestamp createdAt = doc.getTimestamp("createdAt");
                            if (title != null && status != null) {
                                statusList.add(new RecentStatusModel(
                                        doc.getId(), title, status, "Report", createdAt));
                            }
                        }
                    }

                    completedQueries[0]++;
                    if (completedQueries[0] == 2) {
                        finalizeAndDisplayStatusList();
                    }
                });
    }

    private void finalizeAndDisplayStatusList() {
        // Sort combining requests and reports by latest first
        statusList.sort((a, b) -> {
            if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
            if (a.getCreatedAt() == null) return 1;
            if (b.getCreatedAt() == null) return -1;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });

        // Limit to 5 recent items total
        if (statusList.size() > 5) {
            statusList = statusList.subList(0, 5);
        }

        updateStatusUI();
    }

    private void updateStatusUI() {
        if (statusList.isEmpty()) {
            tvEmptyStatus.setVisibility(View.VISIBLE);
            rvRecentStatus.setVisibility(View.GONE);
        } else {
            tvEmptyStatus.setVisibility(View.GONE);
            rvRecentStatus.setVisibility(View.VISIBLE);
        }
        statusAdapter.updateList(statusList);
    }

    private void showRequestDetailsModal(String requestId) {
        db.collection("requests").document(requestId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        RequestModel request = documentSnapshot.toObject(RequestModel.class);
                        if (request != null) {
                            request.requestId = documentSnapshot.getId();
                            
                            // Build the modal view programmatically or using a layout
                            // We will use standard AlertDialog
                            StringBuilder info = new StringBuilder();
                            info.append("Document: ").append(request.getDocumentType()).append("\n");
                            info.append("Status: ").append(request.getStatus().toUpperCase()).append("\n\n");
                            info.append("Quantity: ").append(request.getQuantity()).append("\n");
                            info.append("Subtotal: ₱").append(String.format(java.util.Locale.getDefault(), "%.2f", request.getSubtotal())).append("\n");
                            
                            if (request.getPurpose() != null && !request.getPurpose().isEmpty()) {
                                info.append("Purpose: ").append(request.getPurpose()).append("\n");
                            }
                            if (request.getPaymentMethod() != null && !request.getPaymentMethod().isEmpty()) {
                                info.append("Payment: ").append(request.getPaymentMethod()).append("\n");
                            }

                            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
                            builder.setTitle("Request Details");
                            builder.setMessage(info.toString());
                            
                            if ("Pending".equalsIgnoreCase(request.getStatus())) {
                                builder.setPositiveButton("Cancel Request", (dialog, which) -> {
                                    db.collection("requests").document(request.requestId).delete()
                                            .addOnSuccessListener(aVoid -> {
                                                android.widget.Toast.makeText(this, "Request cancelled and deleted", android.widget.Toast.LENGTH_SHORT).show();
                                                loadRecentStatus(); // refresh list
                                            });
                                });
                            }
                            
                            builder.setNegativeButton("Close", (dialog, which) -> dialog.dismiss());
                            
                            androidx.appcompat.app.AlertDialog dialog = builder.create();
                            dialog.show();
                            
                            // Style the cancel button to red if it exists
                            if ("Pending".equalsIgnoreCase(request.getStatus())) {
                                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.RED);
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    android.widget.Toast.makeText(this, "Failed to load request details", android.widget.Toast.LENGTH_SHORT).show();
                });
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
                                                loadRecentStatus(); // refresh list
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