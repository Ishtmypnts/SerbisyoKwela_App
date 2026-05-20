package com.example.serbisyokwela;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PendingRequestAdapter extends
        RecyclerView.Adapter<PendingRequestAdapter.PendingViewHolder> {

    Context context;
    List<RequestModel> pendingList;

    public PendingRequestAdapter(Context context,
                                 List<RequestModel> pendingList) {
        this.context = context;
        this.pendingList = pendingList;
    }

    @NonNull
    @Override
    public PendingViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                                int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_pending_request_card, parent, false);
        return new PendingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PendingViewHolder holder,
                                 int position) {
        RequestModel item = pendingList.get(position);

        holder.tvStudentName.setText(item.getStudentName() != null ? item.getStudentName() : "Unknown");
        holder.tvDocumentType.setText(item.getDocumentType());
        holder.tvStatus.setText(item.getStatus() != null ? item.getStatus().toUpperCase() : "PENDING");

        // Format date
        if (item.getCreatedAt() != null) {
            Date date = item.getCreatedAt().toDate();
            String formattedDate = new SimpleDateFormat(
                    "MMM dd, yyyy", Locale.getDefault()).format(date);
            holder.tvDate.setText(formattedDate);
        } else {
            holder.tvDate.setText("");
        }

        String status = item.getStatus() != null ? item.getStatus() : "Pending";
        // Set status color
        switch (status) {
            case "Pending":
                holder.cardPendingStatus.setCardBackgroundColor(
                        Color.parseColor("#FFF3CD"));
                break;
            case "Approved":
                holder.cardPendingStatus.setCardBackgroundColor(
                        Color.parseColor("#D4EDDA"));
                break;
            case "Completed":
                holder.cardPendingStatus.setCardBackgroundColor(
                        Color.parseColor("#CCE5FF"));
                break;
            case "Rejected":
                holder.cardPendingStatus.setCardBackgroundColor(
                        Color.parseColor("#F8D7DA"));
                break;
            default:
                holder.cardPendingStatus.setCardBackgroundColor(
                        Color.parseColor("#E0E0E0"));
                break;
        }

        // Open details activity on card click
        holder.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(context, StaffRequestsInfo.class);
            intent.putExtra("requestId", item.getRequestId());
            intent.putExtra("studentName", item.getStudentName());
            intent.putExtra("studentId", item.getStudentId());
            intent.putExtra("course", item.getCourse());
            intent.putExtra("documentType", item.getDocumentType());
            intent.putExtra("quantity", item.getQuantity());
            intent.putExtra("purpose", item.getPurpose());
            intent.putExtra("additionalInfo", item.getAdditionalInfo());
            intent.putExtra("status", item.getStatus());
            intent.putExtra("subtotal", item.getSubtotal());
            intent.putExtra("paymentMethod", item.getPaymentMethod());
            intent.putExtra("receiptUrl", item.getReceiptUrl());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return pendingList.size();
    }

    public void updateList(List<RequestModel> newList) {
        pendingList = newList;
        notifyDataSetChanged();
    }

    static class PendingViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvDocumentType, tvDate, tvStatus;
        MaterialCardView cardPendingStatus;

        public PendingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tv_student_name);
            tvDocumentType = itemView.findViewById(R.id.tv_document_type);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvStatus = itemView.findViewById(R.id.tv_status);
            cardPendingStatus = itemView.findViewById(R.id.card_pending_status);
        }
    }
}
