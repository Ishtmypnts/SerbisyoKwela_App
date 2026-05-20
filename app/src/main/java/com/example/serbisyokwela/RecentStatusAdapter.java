package com.example.serbisyokwela;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class RecentStatusAdapter extends
        RecyclerView.Adapter<RecentStatusAdapter.StatusViewHolder> {

    Context context;
    List<RecentStatusModel> statusList;

    public interface OnItemClickListener {
        void onItemClick(RecentStatusModel item);
    }
    private OnItemClickListener listener;

    public RecentStatusAdapter(Context context,
                               List<RecentStatusModel> statusList,
                               OnItemClickListener listener) {
        this.context = context;
        this.statusList = statusList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StatusViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                               int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_recent_status_card, parent, false);
        return new StatusViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StatusViewHolder holder,
                                 int position) {
        RecentStatusModel item = statusList.get(position);

        holder.tvStatusTitle.setText(item.getTitle());
        holder.tvTypeLabel.setText(item.getType());
        holder.tvStatusTag.setText(item.getStatus().toUpperCase());

        // Set icon based on type
        if (item.getType().equals("Request")) {
            holder.ivTypeIcon.setImageResource(R.drawable.ic_requests);
        } else {
            holder.ivTypeIcon.setImageResource(R.drawable.report_logo);
        }

        // Set status color — same as StudentMyRequestsScreen
        switch (item.getStatus()) {
            case "Pending":
                holder.cardStatusTag.setCardBackgroundColor(
                        Color.parseColor("#FFF3CD"));
                break;
            case "Approved":
                holder.cardStatusTag.setCardBackgroundColor(
                        Color.parseColor("#D4EDDA"));
                break;
            case "Completed":
                holder.cardStatusTag.setCardBackgroundColor(
                        Color.parseColor("#CCE5FF"));
                break;
            case "Rejected":
                holder.cardStatusTag.setCardBackgroundColor(
                        Color.parseColor("#F8D7DA"));
                break;
            case "Resolved":
                holder.cardStatusTag.setCardBackgroundColor(
                        Color.parseColor("#CCE5FF"));
                break;
            default:
                holder.cardStatusTag.setCardBackgroundColor(
                        Color.parseColor("#E0E0E0"));
                break;
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() { return statusList.size(); }

    public void updateList(List<RecentStatusModel> newList) {
        statusList = newList;
        notifyDataSetChanged();
    }

    static class StatusViewHolder extends RecyclerView.ViewHolder {
        TextView tvStatusTitle, tvTypeLabel, tvStatusTag;
        MaterialCardView cardStatusTag;
        ImageView ivTypeIcon;

        public StatusViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStatusTitle = itemView.findViewById(R.id.tv_status_title);
            tvTypeLabel = itemView.findViewById(R.id.tv_type_label);
            tvStatusTag = itemView.findViewById(R.id.tv_status_tag);
            cardStatusTag = itemView.findViewById(R.id.card_status_tag);
            ivTypeIcon = itemView.findViewById(R.id.iv_type_icon);
        }
    }
}