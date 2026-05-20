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

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.RequestViewHolder> {

    Context context;
    List<RequestModel> requestList;

    public interface OnItemClickListener {
        void onItemClick(RequestModel request);
    }
    private OnItemClickListener listener;

    public RequestAdapter(Context context, List<RequestModel> requestList, OnItemClickListener listener) {
        this.context = context;
        this.requestList = requestList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_request_card, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        RequestModel request = requestList.get(position);

        holder.tvDocumentType.setText(request.getDocumentType());

        // Format date
        if (request.getCreatedAt() != null) {
            Date date = request.getCreatedAt().toDate();
            String formattedDate = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.getDefault()).format(date);
            holder.tvDate.setText(formattedDate);
        }

        // Set status text
        holder.tvStatus.setText(request.getStatus().toUpperCase());

        // Set status color
        switch (request.getStatus()) {
            case "Pending":
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#FFF3CD"));
                break;
            case "Approved":
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#D4EDDA"));
                break;
            case "Completed":
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#CCE5FF"));
                break;
            case "Rejected":
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#F8D7DA"));
                break;
            default:
                holder.cardStatus.setCardBackgroundColor(
                        Color.parseColor("#E0E0E0"));
                break;
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(request);
            }
        });
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public void updateList(List<RequestModel> newList) {
        requestList = newList;
        notifyDataSetChanged();
    }

    static class RequestViewHolder extends RecyclerView.ViewHolder {
        TextView tvDocumentType, tvDate, tvStatus;
        MaterialCardView cardStatus;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDocumentType = itemView.findViewById(R.id.tv_document_type);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvStatus = itemView.findViewById(R.id.tv_status);
            cardStatus = itemView.findViewById(R.id.card_status);
        }
    }
}