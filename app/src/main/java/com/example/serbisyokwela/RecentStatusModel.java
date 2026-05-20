package com.example.serbisyokwela;

import com.google.firebase.Timestamp;

public class RecentStatusModel {
    String id;      // Document ID for request or report
    String title;   // Document type or Report title
    String status;  // Pending, Approved, Completed, Rejected, Resolved
    String type;    // "Request" or "Report"
    Timestamp createdAt;

    public RecentStatusModel(String id, String title, String status, String type, Timestamp createdAt) {
        this.id = id;
        this.title = title;
        this.status = status;
        this.type = type;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }
    public String getType() { return type; }
    public Timestamp getCreatedAt() { return createdAt; }
}