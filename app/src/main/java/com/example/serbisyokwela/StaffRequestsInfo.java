package com.example.serbisyokwela;

import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.NumberFormat;
import java.util.Locale;

public class StaffRequestsInfo extends AppCompatActivity {

    private String requestId, studentName, studentId, course;
    private String documentType, purpose, additionalInfo, status, paymentMethod, receiptUrl;
    private int quantity;
    private double subtotal;

    private TextView tvStudentName, tvStudentId, tvCourse;
    private TextView tvDocumentType, tvStatusBadge, tvQuantity, tvSubtotal, tvPurpose, tvAdditionalInfo;
    private TextView tvPaymentMethod, tvPaymentIcon, tvTapZoom, tvNoReceipt, tvProcessed;
    private MaterialCardView cardStatusBadge;
    private FrameLayout layoutReceipt;
    private ImageView ivReceipt;
    private MaterialButton btnApprove, btnReject;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_requests_info);

        db = FirebaseFirestore.getInstance();

        // Connect UI Elements
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvStudentName = findViewById(R.id.tv_student_name);
        tvStudentId = findViewById(R.id.tv_student_id);
        tvCourse = findViewById(R.id.tv_course);
        
        tvDocumentType = findViewById(R.id.tv_document_type);
        tvStatusBadge = findViewById(R.id.tv_status_badge);
        cardStatusBadge = findViewById(R.id.card_status_badge);
        tvQuantity = findViewById(R.id.tv_quantity);
        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvPurpose = findViewById(R.id.tv_purpose);
        tvAdditionalInfo = findViewById(R.id.tv_additional_info);
        
        tvPaymentMethod = findViewById(R.id.tv_payment_method);
        tvPaymentIcon = findViewById(R.id.tv_payment_icon);
        layoutReceipt = findViewById(R.id.layout_receipt);
        ivReceipt = findViewById(R.id.iv_receipt);
        tvTapZoom = findViewById(R.id.tv_tap_zoom);
        tvNoReceipt = findViewById(R.id.tv_no_receipt);
        
        btnApprove = findViewById(R.id.btn_approve);
        btnReject = findViewById(R.id.btn_reject);
        tvProcessed = findViewById(R.id.tv_processed);

        // Get Intent Extras
        Intent intent = getIntent();
        if (intent != null) {
            requestId = intent.getStringExtra("requestId");
            studentName = intent.getStringExtra("studentName");
            studentId = intent.getStringExtra("studentId");
            course = intent.getStringExtra("course");
            documentType = intent.getStringExtra("documentType");
            quantity = intent.getIntExtra("quantity", 1);
            purpose = intent.getStringExtra("purpose");
            additionalInfo = intent.getStringExtra("additionalInfo");
            status = intent.getStringExtra("status");
            subtotal = intent.getDoubleExtra("subtotal", 0.0);
            paymentMethod = intent.getStringExtra("paymentMethod");
            receiptUrl = intent.getStringExtra("receiptUrl");
        }

        bindDataToViews();
        setupActionButtons();
    }

    private void bindDataToViews() {
        // Null checks and defaults
        tvStudentName.setText(studentName != null ? studentName : "--");
        tvStudentId.setText(studentId != null ? studentId : "--");
        tvCourse.setText(course != null ? course : "--");

        tvDocumentType.setText(documentType != null ? documentType : "--");
        tvQuantity.setText(quantity + " copies");
        tvPurpose.setText(purpose != null ? purpose : "--");
        
        if (additionalInfo != null && !additionalInfo.isEmpty()) {
            tvAdditionalInfo.setText(additionalInfo);
        } else {
            tvAdditionalInfo.setText("None");
        }

        // Format subtotal
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
        tvSubtotal.setText(format.format(subtotal).replace("PHP", "₱"));

        // Status Badge
        String displayStatus = status != null ? status : "Pending";
        tvStatusBadge.setText(displayStatus.toUpperCase());
        
        switch (displayStatus) {
            case "Pending":
                cardStatusBadge.setCardBackgroundColor(Color.parseColor("#FF9800")); // Orange
                tvStatusBadge.setTextColor(Color.WHITE);
                break;
            case "Approved":
                cardStatusBadge.setCardBackgroundColor(Color.parseColor("#4CAF50")); // Green
                tvStatusBadge.setTextColor(Color.WHITE);
                break;
            case "Rejected":
                cardStatusBadge.setCardBackgroundColor(Color.parseColor("#F44336")); // Red
                tvStatusBadge.setTextColor(Color.WHITE);
                break;
            default:
                cardStatusBadge.setCardBackgroundColor(Color.parseColor("#E0E0E0"));
                tvStatusBadge.setTextColor(Color.BLACK);
                break;
        }

        // Payment Proof
        tvPaymentMethod.setText(paymentMethod != null ? paymentMethod : "Walk-in");
        if ("GCash".equalsIgnoreCase(paymentMethod)) {
            tvPaymentIcon.setText("G");
            tvPaymentIcon.setBackgroundColor(Color.parseColor("#0496c7")); // Blue
            layoutReceipt.setVisibility(View.VISIBLE);
            tvTapZoom.setVisibility(View.VISIBLE);
            tvNoReceipt.setVisibility(View.GONE);

            if (receiptUrl != null && !receiptUrl.isEmpty()) {
                Glide.with(this).load(receiptUrl).into(ivReceipt);
                ivReceipt.setOnClickListener(v -> showZoomImageDialog(receiptUrl));
            }
        } else {
            // Walk-in
            tvPaymentIcon.setText("W");
            tvPaymentIcon.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
            layoutReceipt.setVisibility(View.GONE);
            tvTapZoom.setVisibility(View.GONE);
            tvNoReceipt.setVisibility(View.VISIBLE);
        }
    }

    private void setupActionButtons() {
        if ("Pending".equalsIgnoreCase(status)) {
            btnApprove.setVisibility(View.VISIBLE);
            btnReject.setVisibility(View.VISIBLE);
            tvProcessed.setVisibility(View.GONE);

            btnApprove.setOnClickListener(v -> showConfirmationDialog("approve"));
            btnReject.setOnClickListener(v -> showRejectModal());
        } else {
            btnApprove.setVisibility(View.GONE);
            btnReject.setVisibility(View.GONE);
            tvProcessed.setVisibility(View.VISIBLE);
        }
    }

    private void showZoomImageDialog(String imageUrl) {
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView zoomImage = new ImageView(this);
        Glide.with(this).load(imageUrl).into(zoomImage);
        zoomImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        zoomImage.setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(zoomImage);
        dialog.show();
    }

    private void showRejectModal() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Enter reason for rejection...");
        
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, 
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.leftMargin = 50;
        params.rightMargin = 50;
        input.setLayoutParams(params);
        container.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Reject Request")
                .setMessage("Please provide a reason for rejecting this request:")
                .setView(container)
                .setPositiveButton("Continue", (dialog, which) -> {
                    String remarks = input.getText().toString().trim();
                    if (remarks.isEmpty()) {
                        remarks = "No reason provided.";
                    }
                    updateRequestStatus("Rejected", remarks);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showConfirmationDialog(String action) {
        String message = action.equals("approve") 
                ? "Are you sure you want to approve this request?" 
                : "Are you sure you want to reject this request?";
        
        String newStatus = action.equals("approve") ? "Approved" : "Rejected";

        new AlertDialog.Builder(this)
                .setTitle("Confirm Action")
                .setMessage(message)
                .setPositiveButton("Yes", (dialog, which) -> updateRequestStatus(newStatus, null))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateRequestStatus(String newStatus, String staffRemarks) {
        if (requestId == null) return;

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Updating request...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("status", newStatus);
        updates.put("updatedAt", Timestamp.now());
        if (staffRemarks != null) {
            updates.put("staffRemarks", staffRemarks);
        }

        db.collection("requests").document(requestId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    // Fetch the userId from the request document to send notification
                    db.collection("requests").document(requestId)
                            .get()
                            .addOnSuccessListener(doc -> {
                                String studentUserId = doc.getString("userId");
                                String docType = doc.getString("documentType");
                                NotificationHelper.notifyRequestStatusChanged(
                                        studentUserId, requestId,
                                        docType != null ? docType : documentType,
                                        newStatus, staffRemarks);
                            });

                    progressDialog.dismiss();
                    String actionText = newStatus.equals("Approved") ? "Request approved successfully" : "Request rejected";
                    com.google.android.material.snackbar.Snackbar.make(findViewById(android.R.id.content), actionText, com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    com.google.android.material.snackbar.Snackbar.make(findViewById(android.R.id.content), "Failed to update: " + e.getMessage(), com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
                });
    }
}
