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

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ReportViewHolder> {

    public interface OnReportClickListener {
        void onReportClick(ReportModel report);
    }

    Context context;
    List<ReportModel> reportList;
    OnReportClickListener listener;

    public ReportAdapter(Context context, List<ReportModel> reportList, OnReportClickListener listener) {
        this.context = context;
        this.reportList = reportList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                               int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_report_card, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder,
                                 int position) {
        ReportModel report = reportList.get(position);

        // ✅ Null checks for all fields
        holder.tvTitle.setText(report.getTitle() != null
                ? report.getTitle() : "No Title");

        holder.tvDescription.setText(report.getDescription() != null
                ? report.getDescription() : "No Description");

        holder.tvStatus.setText(report.getStatus() != null
                ? report.getStatus().toUpperCase() : "PENDING");

        // Format date
        if (report.getCreatedAt() != null) {
            Date date = report.getCreatedAt().toDate();
            String formattedDate = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.getDefault()).format(date);
            holder.tvDate.setText(formattedDate);
        } else {
            holder.tvDate.setText("--");
        }

        // Set status color
        String status = report.getStatus() != null
                ? report.getStatus() : "Pending";

        switch (status) {
            case "Pending":
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#FFF3CD"));
                break;
            case "Resolved":
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#CCE5FF"));
                break;
            default:
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#E0E0E0"));
                break;
        }

        // Set click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReportClick(report);
            }
        });
    }

    @Override
    public int getItemCount() { return reportList.size(); }

    public void updateList(List<ReportModel> newList) {
        reportList = newList;
        notifyDataSetChanged();
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDescription, tvStatus, tvDate;
        MaterialCardView cardStatus;

        public ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_report_title);
            tvDescription = itemView.findViewById(R.id.tv_report_description);
            tvStatus = itemView.findViewById(R.id.tv_report_status);
            tvDate = itemView.findViewById(R.id.tv_report_date);
            cardStatus = itemView.findViewById(R.id.card_report_status);
        }
    }
}