package com.example.serbisyokwela;

import com.google.firebase.Timestamp;

public class NotificationModel {

    String notificationId;
    String userId;        // The student who receives this notification
    String title;         // e.g. "Request Approved"
    String message;       // e.g. "Your request for Official Transcript has been approved."
    String type;          // "request" or "report"
    String referenceId;   // The request or report ID
    boolean read;
    Timestamp createdAt;

    // Required empty constructor for Firestore
    public NotificationModel() {}

    public String getNotificationId() { return notificationId; }
    public String getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getType() { return type; }
    public String getReferenceId() { return referenceId; }
    public boolean isRead() { return read; }
    public Timestamp getCreatedAt() { return createdAt; }
}
