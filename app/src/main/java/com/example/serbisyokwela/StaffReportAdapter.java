package com.example.serbisyokwela;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StaffReportAdapter extends
        RecyclerView.Adapter<StaffReportAdapter.StaffReportViewHolder> {

    Context context;
    List<ReportModel> reportList;

    public StaffReportAdapter(Context context, List<ReportModel> reportList) {
        this.context = context;
        this.reportList = reportList;
    }

    @NonNull
    @Override
    public StaffReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                                     int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_staff_report_card, parent, false);
        return new StaffReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StaffReportViewHolder holder,
                                 int position) {
        ReportModel report = reportList.get(position);

        // Title
        holder.tvTitle.setText(report.getTitle() != null
                ? report.getTitle() : "Untitled Report");

        // Description
        holder.tvDescription.setText(report.getDescription() != null
                ? report.getDescription() : "No description provided.");

        // Date + ID
        String meta = "";
        if (report.getCreatedAt() != null) {
            Date date = report.getCreatedAt().toDate();
            meta = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    .format(date);
        }
        if (report.getReportId() != null) {
            String shortId = report.getReportId().length() > 6
                    ? report.getReportId().substring(0, 6).toUpperCase()
                    : report.getReportId().toUpperCase();
            meta += " • ID: AR-" + shortId;
        }
        holder.tvMeta.setText(meta);

        // Status badge
        String status = report.getStatus() != null ? report.getStatus() : "Pending";

        if (status.equals("Resolved")) {
            holder.tvStatusText.setText("Resolved");
            holder.cardStatusBadge.setCardBackgroundColor(
                    Color.parseColor("#D4EDDA"));
            holder.viewStatusDot.setBackground(createDot("#28A745"));
            // Hide the buttons for resolved reports
            holder.btnMarkResolved.setVisibility(View.GONE);
            holder.btnBlacklistUser.setVisibility(View.GONE);
        } else {
            // Pending / Open
            holder.tvStatusText.setText("Open");
            holder.cardStatusBadge.setCardBackgroundColor(
                    Color.parseColor("#CCE5FF"));
            holder.viewStatusDot.setBackground(createDot("#0496C7"));
            // Show the buttons
            holder.btnMarkResolved.setVisibility(View.VISIBLE);
            holder.btnBlacklistUser.setVisibility(View.VISIBLE);
        }

        // Category icon
        holder.ivCategoryIcon.setImageResource(R.drawable.icon_warning_24);
        holder.ivCategoryIcon.setColorFilter(
                context.getResources().getColor(R.color.medium_blue, context.getTheme()));

        // Attached Photo
        if (report.getPhotoUrl() != null && !report.getPhotoUrl().isEmpty()) {
            holder.cardPhotoContainer.setVisibility(View.VISIBLE);
            Glide.with(context)
                    .load(report.getPhotoUrl())
                    .centerCrop()
                    .into(holder.ivReportPhoto);
        } else {
            holder.cardPhotoContainer.setVisibility(View.GONE);
        }

        // Mark as Resolved button
        holder.btnMarkResolved.setOnClickListener(v -> {
            if (report.getReportId() == null) return;

            holder.btnMarkResolved.setEnabled(false);
            holder.btnMarkResolved.setText("Resolving...");

            FirebaseFirestore.getInstance()
                    .collection("reports")
                    .document(report.getReportId())
                    .update(
                            "status", "Resolved",
                            "updatedAt", Timestamp.now()
                    )
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(context,
                                "Report marked as Resolved!",
                                Toast.LENGTH_SHORT).show();

                        // Send notification to the student
                        NotificationHelper.notifyReportStatusChanged(
                                report.getUserId(),
                                report.getReportId(),
                                report.getTitle() != null ? report.getTitle() : "Report",
                                "Resolved");

                        // Update locally
                        report.status = "Resolved";
                        notifyItemChanged(position);
                    })
                    .addOnFailureListener(e -> {
                        holder.btnMarkResolved.setEnabled(true);
                        holder.btnMarkResolved.setText("Mark as Resolved");
                        Toast.makeText(context,
                                "Failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
        });

        // Manage User button (Blacklist/Unblacklist)
        holder.btnBlacklistUser.setOnClickListener(v -> {
            if (report.getUserId() == null) return;

            holder.btnBlacklistUser.setEnabled(false);
            holder.btnBlacklistUser.setText("Checking...");

            // Fetch current user status first
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(report.getUserId())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        holder.btnBlacklistUser.setEnabled(true);
                        holder.btnBlacklistUser.setText("Manage User");

                        if (documentSnapshot.exists()) {
                            Boolean isBlacklisted = documentSnapshot.getBoolean("isBlacklisted");
                            boolean currentlyBlacklisted = (isBlacklisted != null && isBlacklisted);

                            String title = currentlyBlacklisted ? "Unblacklist User" : "Blacklist User";
                            String message = currentlyBlacklisted 
                                    ? "Are you sure you want to unblacklist this user? They will be able to submit reports again."
                                    : "Are you sure you want to blacklist this user? They will no longer be able to submit reports.";
                            String positiveBtnText = currentlyBlacklisted ? "Unblacklist" : "Blacklist";

                            new androidx.appcompat.app.AlertDialog.Builder(context)
                                    .setTitle(title)
                                    .setMessage(message)
                                    .setPositiveButton(positiveBtnText, (dialog, which) -> {
                                        holder.btnBlacklistUser.setEnabled(false);
                                        holder.btnBlacklistUser.setText("Updating...");

                                        FirebaseFirestore.getInstance()
                                                .collection("users")
                                                .document(report.getUserId())
                                                .update("isBlacklisted", !currentlyBlacklisted)
                                                .addOnSuccessListener(aVoid -> {
                                                    holder.btnBlacklistUser.setText("Success");
                                                    android.widget.Toast.makeText(context, "User status updated successfully.", android.widget.Toast.LENGTH_SHORT).show();
                                                    new android.os.Handler().postDelayed(() -> {
                                                        holder.btnBlacklistUser.setEnabled(true);
                                                        holder.btnBlacklistUser.setText("Manage User");
                                                    }, 2000);
                                                })
                                                .addOnFailureListener(e -> {
                                                    holder.btnBlacklistUser.setEnabled(true);
                                                    holder.btnBlacklistUser.setText("Manage User");
                                                    android.widget.Toast.makeText(context, "Failed: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
                                                });
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                        } else {
                            android.widget.Toast.makeText(context, "User data not found.", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        holder.btnBlacklistUser.setEnabled(true);
                        holder.btnBlacklistUser.setText("Manage User");
                        android.widget.Toast.makeText(context, "Failed to fetch user status.", android.widget.Toast.LENGTH_SHORT).show();
                    });
        });
    }

    @Override
    public int getItemCount() {
        return reportList.size();
    }

    public void updateList(List<ReportModel> newList) {
        reportList = newList;
        notifyDataSetChanged();
    }

    /**
     * Create a small circular drawable for the status dot.
     */
    private GradientDrawable createDot(String colorHex) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Color.parseColor(colorHex));
        dot.setSize(12, 12);
        return dot;
    }

    static class StaffReportViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCategoryIcon, ivReportPhoto;
        TextView tvTitle, tvMeta, tvStatusText, tvDescription;
        View viewStatusDot;
        MaterialCardView cardStatusBadge, cardPhotoContainer;
        MaterialButton btnMarkResolved, btnBlacklistUser;

        public StaffReportViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            ivReportPhoto = itemView.findViewById(R.id.iv_report_photo);
            tvTitle = itemView.findViewById(R.id.tv_report_title);
            tvMeta = itemView.findViewById(R.id.tv_report_meta);
            tvStatusText = itemView.findViewById(R.id.tv_status_text);
            tvDescription = itemView.findViewById(R.id.tv_report_description);
            viewStatusDot = itemView.findViewById(R.id.view_status_dot);
            cardStatusBadge = itemView.findViewById(R.id.card_status_badge);
            cardPhotoContainer = itemView.findViewById(R.id.card_photo_container);
            btnMarkResolved = itemView.findViewById(R.id.btn_mark_resolved);
            btnBlacklistUser = itemView.findViewById(R.id.btn_blacklist_user);
        }
    }
}
