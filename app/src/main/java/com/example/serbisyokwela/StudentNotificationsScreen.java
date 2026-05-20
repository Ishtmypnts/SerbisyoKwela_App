package com.example.serbisyokwela;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

public class StudentNotificationsScreen extends AppCompatActivity {

    private static final String TAG = "StudentNotifications";

    RecyclerView rvNotifications;
    TextView tvEmpty, tvMarkAllRead;
    NotificationAdapter adapter;
    List<NotificationModel> notificationList = new ArrayList<>();

    FirebaseAuth mAuth;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_notifications);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect UI
        rvNotifications = findViewById(R.id.rv_notifications);
        tvEmpty = findViewById(R.id.tv_empty_notifications);
        tvMarkAllRead = findViewById(R.id.tv_mark_all_read);

        // Setup RecyclerView
        adapter = new NotificationAdapter(this, notificationList);
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);

        // Back arrow
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());

        // Mark all read
        tvMarkAllRead.setOnClickListener(v -> markAllAsRead());

        // Load notifications
        loadNotifications();
    }

    /**
     * Load notifications for the current user from Firestore (real-time).
     */
    private void loadNotifications() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("notifications")
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed.", e);
                        return;
                    }

                    if (snapshots == null) return;

                    notificationList.clear();
                    for (var doc : snapshots.getDocuments()) {
                        NotificationModel notif = doc.toObject(NotificationModel.class);
                        if (notif != null) {
                            notif.notificationId = doc.getId();
                            notificationList.add(notif);
                        }
                    }

                    // Update UI
                    if (notificationList.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        rvNotifications.setVisibility(View.GONE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        rvNotifications.setVisibility(View.VISIBLE);
                    }

                    adapter.updateList(notificationList);
                });
    }

    /**
     * Mark all unread notifications as read.
     */
    private void markAllAsRead() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("notifications")
                .whereEqualTo("userId", userId)
                .whereEqualTo("read", false)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (snapshots.isEmpty()) {
                        Toast.makeText(this, "All notifications are already read",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    WriteBatch batch = db.batch();
                    for (var doc : snapshots.getDocuments()) {
                        batch.update(doc.getReference(), "read", true);
                    }
                    batch.commit()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "All marked as read",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(err -> {
                                Toast.makeText(this, "Failed to update",
                                        Toast.LENGTH_SHORT).show();
                            });
                });
    }
}
