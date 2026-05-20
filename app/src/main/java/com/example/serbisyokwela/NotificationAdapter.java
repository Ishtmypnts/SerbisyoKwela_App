package com.example.serbisyokwela;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class NotificationAdapter extends
        RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    Context context;
    List<NotificationModel> notificationList;

    public NotificationAdapter(Context context, List<NotificationModel> notificationList) {
        this.context = context;
        this.notificationList = notificationList;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_notification_card, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        NotificationModel notif = notificationList.get(position);

        // Title
        holder.tvTitle.setText(notif.getTitle() != null ? notif.getTitle() : "Notification");

        // Message
        holder.tvMessage.setText(notif.getMessage() != null ? notif.getMessage() : "");

        // Time
        if (notif.getCreatedAt() != null) {
            holder.tvTime.setText(getTimeAgo(notif.getCreatedAt().toDate()));
        } else {
            holder.tvTime.setText("Just now");
        }

        // Icon based on type
        if ("report".equals(notif.getType())) {
            holder.tvIcon.setText("🔧");
            holder.cardIcon.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
        } else {
            // request
            holder.tvIcon.setText("📄");
            holder.cardIcon.setCardBackgroundColor(Color.parseColor("#E3F2FD"));
        }

        // Unread indicator
        if (!notif.isRead()) {
            holder.viewUnreadDot.setVisibility(View.VISIBLE);
            holder.tvTitle.setTypeface(null, Typeface.BOLD);
            holder.itemView.setBackgroundColor(Color.parseColor("#F5F9FF"));
        } else {
            holder.viewUnreadDot.setVisibility(View.GONE);
            holder.tvTitle.setTypeface(null, Typeface.NORMAL);
            holder.itemView.setBackgroundColor(Color.TRANSPARENT);
        }

        // On click → mark as read and show delete modal
        holder.itemView.setOnClickListener(v -> {
            if (!notif.isRead() && notif.getNotificationId() != null) {
                FirebaseFirestore.getInstance()
                        .collection("notifications")
                        .document(notif.getNotificationId())
                        .update("read", true)
                        .addOnSuccessListener(aVoid -> {
                            notif.read = true;
                            notifyItemChanged(position);
                        });
            }

            new androidx.appcompat.app.AlertDialog.Builder(context)
                    .setTitle("Delete Notification")
                    .setMessage("Do you want to delete this notification?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        if (notif.getNotificationId() != null) {
                            FirebaseFirestore.getInstance()
                                    .collection("notifications")
                                    .document(notif.getNotificationId())
                                    .delete()
                                    .addOnSuccessListener(aVoid -> {
                                        android.widget.Toast.makeText(context, "Notification deleted", android.widget.Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e -> {
                                        android.widget.Toast.makeText(context, "Failed to delete", android.widget.Toast.LENGTH_SHORT).show();
                                    });
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return notificationList.size();
    }

    public void updateList(List<NotificationModel> newList) {
        notificationList = newList;
        notifyDataSetChanged();
    }

    /**
     * Convert a date into a human-readable "time ago" string.
     */
    private String getTimeAgo(Date date) {
        long diffMs = System.currentTimeMillis() - date.getTime();
        long minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs);
        long hours = TimeUnit.MILLISECONDS.toHours(diffMs);
        long days = TimeUnit.MILLISECONDS.toDays(diffMs);

        if (minutes < 1) return "Just now";
        if (minutes < 60) return minutes + " min ago";
        if (hours < 24) return hours + " hr ago";
        if (days < 7) return days + " day" + (days > 1 ? "s" : "") + " ago";

        return new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date);
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardIcon;
        TextView tvIcon, tvTitle, tvMessage, tvTime;
        View viewUnreadDot;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardIcon = itemView.findViewById(R.id.card_notif_icon);
            tvIcon = itemView.findViewById(R.id.tv_notif_icon);
            tvTitle = itemView.findViewById(R.id.tv_notif_title);
            tvMessage = itemView.findViewById(R.id.tv_notif_message);
            tvTime = itemView.findViewById(R.id.tv_notif_time);
            viewUnreadDot = itemView.findViewById(R.id.view_unread_dot);
        }
    }
}
