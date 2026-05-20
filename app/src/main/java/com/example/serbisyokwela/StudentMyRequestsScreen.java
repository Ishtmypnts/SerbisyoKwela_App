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
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class StudentMyRequestsScreen extends AppCompatActivity {

    // UI Elements
    RecyclerView rvRequests;
    TextView tvEmpty;
    MaterialButton btnNewRequest;
    AutoCompleteTextView actvFilter;
    LinearLayout navHome, navAc, navStudy, navProgress;

    // Filter options
    String[] filterOptions = {"All", "Pending", "Approved", "Rejected"};

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    // Adapter
    RequestAdapter adapter;
    List<RequestModel> allRequests = new ArrayList<>();

    // Pagination variables
    int currentPage = 1;
    final int ITEMS_PER_PAGE = 10;
    List<RequestModel> filteredRequests = new ArrayList<>();
    
    // Pagination UI
    LinearLayout layoutPagination;
    MaterialButton btnPrevPage, btnNextPage;
    TextView tvPageInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_my_requests_screen);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        rvRequests = findViewById(R.id.rv_requests);
        tvEmpty = findViewById(R.id.tv_empty);
        btnNewRequest = findViewById(R.id.btn_new_request);
        actvFilter = findViewById(R.id.actv_status_filter);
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
        adapter = new RequestAdapter(this, allRequests, request -> {
            showRequestDetailsModal(request.requestId);
        });
        rvRequests.setLayoutManager(new LinearLayoutManager(this));
        rvRequests.setAdapter(adapter);

        // Load requests from Firestore
        loadRequests();

        // Setup Filter Dropdown
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                filterOptions);
        actvFilter.setAdapter(filterAdapter);
        actvFilter.setText("All", false);

        actvFilter.setOnItemClickListener((parent, view, position, id) -> {
            String selected = filterOptions[position];
            filterRequests(selected);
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

        // New Request button
        btnNewRequest.setOnClickListener(v -> {
            Intent intent = new Intent(this, StudentRequestScreen.class);
            startActivity(intent);
        });

        // Bottom Navigation
        navHome.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentHomeScreen.class));
            finish();
        });
        navAc.setOnClickListener(v -> {
            // Already here
        });
        navStudy.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentCampusReportsScreen.class));
            finish();
        });
        navProgress.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentProfile.class));
            finish();
        });
    }

    private void loadRequests() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("requests")
                .whereEqualTo("userId", userId)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;

                    allRequests.clear();
                    for (var doc : snapshots.getDocuments()) {
                        RequestModel request = doc.toObject(RequestModel.class);
                        if (request != null) {
                            request.requestId = doc.getId();
                            allRequests.add(request);
                        }
                    }

                    // Sort locally by createdAt descending
                    allRequests.sort((a, b) -> {
                        if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                        if (a.getCreatedAt() == null) return 1;
                        if (b.getCreatedAt() == null) return -1;
                        return b.getCreatedAt().compareTo(a.getCreatedAt());
                    });

                    // Re-apply current filter
                    filterRequests(actvFilter.getText().toString());
                });
    }

    private void filterRequests(String filter) {
        filteredRequests.clear();
        if (filter.equals("All")) {
            filteredRequests.addAll(allRequests);
        } else {
            for (RequestModel r : allRequests) {
                if (r.getStatus() != null && r.getStatus().equalsIgnoreCase(filter)) {
                    filteredRequests.add(r);
                }
            }
        }
        
        // Reset pagination
        currentPage = 1;
        displayCurrentPage();
    }

    private void displayCurrentPage() {
        if (filteredRequests.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvRequests.setVisibility(View.GONE);
            layoutPagination.setVisibility(View.GONE);
            adapter.updateList(new ArrayList<>());
            return;
        }

        tvEmpty.setVisibility(View.GONE);
        rvRequests.setVisibility(View.VISIBLE);

        int maxPage = (int) Math.ceil((double) filteredRequests.size() / ITEMS_PER_PAGE);
        int startIndex = (currentPage - 1) * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, filteredRequests.size());

        List<RequestModel> pageItems = filteredRequests.subList(startIndex, endIndex);
        adapter.updateList(pageItems);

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

    private void showRequestDetailsModal(String requestId) {
        db.collection("requests").document(requestId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        RequestModel request = documentSnapshot.toObject(RequestModel.class);
                        if (request != null) {
                            request.requestId = documentSnapshot.getId();
                            
                            // Build the modal view programmatically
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
                                                // the snapshot listener will automatically refresh the list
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
}