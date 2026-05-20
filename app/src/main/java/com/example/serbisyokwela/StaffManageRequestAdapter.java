package com.example.serbisyokwela;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StaffManageRequestAdapter extends
        RecyclerView.Adapter<StaffManageRequestAdapter.ManageRequestViewHolder> {

    Context context;
    List<RequestModel> requestList;
    String currentTab; // "Pending", "Approved", "Rejected"

    public StaffManageRequestAdapter(Context context,
                                     List<RequestModel> requestList,
                                     String currentTab) {
        this.context = context;
        this.requestList = requestList;
        this.currentTab = currentTab;
    }

    @NonNull
    @Override
    public ManageRequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                                       int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_staff_manage_request_card, parent, false);
        return new ManageRequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ManageRequestViewHolder holder,
                                 int position) {
        RequestModel request = requestList.get(position);

        // Student Name
        String name = request.getStudentName() != null
                ? request.getStudentName() : "Unknown Student";
        holder.tvStudentName.setText(name);

        // Initials
        String initials = getInitials(name);
        holder.tvInitials.setText(initials);

        // Student ID
        String studentId = request.getStudentId() != null
                ? request.getStudentId() : "--";
        holder.tvStudentId.setText("ID: " + studentId);

        // Date
        if (request.getCreatedAt() != null) {
            Date date = request.getCreatedAt().toDate();
            String formattedDate = new SimpleDateFormat(
                    "MMM dd, yyyy", Locale.getDefault()).format(date);
            holder.tvDate.setText(formattedDate);
        } else {
            holder.tvDate.setText("--");
        }

        // Document details
        holder.tvDocumentType.setText(request.getDocumentType() != null
                ? request.getDocumentType() : "--");
        holder.tvQuantity.setText(String.valueOf(request.getQuantity()));
        holder.tvPurpose.setText(request.getPurpose() != null
                ? request.getPurpose() : "--");

        // Hide action buttons, show badge
        holder.layoutActionButtons.setVisibility(View.GONE);
        holder.cardStatusBadge.setVisibility(View.VISIBLE);

        String status = request.getStatus() != null
                ? request.getStatus() : "Pending";
        holder.tvStatusBadge.setText(status.toUpperCase());

        switch (status) {
            case "Pending":
                holder.cardStatusBadge.setCardBackgroundColor(
                        Color.parseColor("#FFF3CD")); // Warning yellow
                break;
            case "Approved":
                holder.cardStatusBadge.setCardBackgroundColor(
                        Color.parseColor("#D4EDDA")); // Success green
                break;
            case "Rejected":
                holder.cardStatusBadge.setCardBackgroundColor(
                        Color.parseColor("#F8D7DA")); // Danger red
                break;
            default:
                holder.cardStatusBadge.setCardBackgroundColor(
                        Color.parseColor("#E0E0E0")); // Default grey
                break;
        }

        // Open details activity on card click
        holder.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(context, StaffRequestsInfo.class);
            intent.putExtra("requestId", request.getRequestId());
            intent.putExtra("studentName", request.getStudentName());
            intent.putExtra("studentId", request.getStudentId());
            intent.putExtra("course", request.getCourse());
            intent.putExtra("documentType", request.getDocumentType());
            intent.putExtra("quantity", request.getQuantity());
            intent.putExtra("purpose", request.getPurpose());
            intent.putExtra("additionalInfo", request.getAdditionalInfo());
            intent.putExtra("status", request.getStatus());
            intent.putExtra("subtotal", request.getSubtotal());
            intent.putExtra("paymentMethod", request.getPaymentMethod());
            intent.putExtra("receiptUrl", request.getReceiptUrl());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public void updateList(List<RequestModel> newList, String tab) {
        requestList = newList;
        currentTab = tab;
        notifyDataSetChanged();
    }



    /**
     * Extract initials from a full name (e.g., "Maria Santos" → "MS").
     */
    private String getInitials(String fullName) {
        if (fullName == null || fullName.isEmpty()) return "??";

        String[] parts = fullName.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0))
                    .toUpperCase();
        } else {
            return ("" + parts[0].charAt(0)).toUpperCase();
        }
    }

    static class ManageRequestViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitials, tvStudentName, tvStudentId, tvDate;
        TextView tvDocumentType, tvQuantity, tvPurpose, tvStatusBadge;
        MaterialCardView cardStatusBadge;
        LinearLayout layoutActionButtons;
        MaterialButton btnApprove, btnReject;

        public ManageRequestViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitials = itemView.findViewById(R.id.tv_initials);
            tvStudentName = itemView.findViewById(R.id.tv_student_name);
            tvStudentId = itemView.findViewById(R.id.tv_student_id);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvDocumentType = itemView.findViewById(R.id.tv_document_type);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            tvPurpose = itemView.findViewById(R.id.tv_purpose);
            tvStatusBadge = itemView.findViewById(R.id.tv_status_badge);
            cardStatusBadge = itemView.findViewById(R.id.card_status_badge);
            layoutActionButtons = itemView.findViewById(R.id.layout_action_buttons);
            btnApprove = itemView.findViewById(R.id.btn_approve);
            btnReject = itemView.findViewById(R.id.btn_reject);
        }
    }
}
