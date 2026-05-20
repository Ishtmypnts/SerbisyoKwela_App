package com.example.serbisyokwela;

import com.google.firebase.Timestamp;

public class ReportModel {

    // ⚠️ These variable names MUST match exactly
    // what you saved in Firestore
    String reportId;
    String userId;
    String studentName;
    String studentId;
    String title;
    String description;
    String photoUrl;
    String location;
    String status;
    String staffRemarks;
    Timestamp createdAt;
    Timestamp updatedAt;

    // Required empty constructor for Firestore
    public ReportModel() {}

    public String getReportId() { return reportId; }
    public String getUserId() { return userId; }
    public String getStudentName() { return studentName; }
    public String getStudentId() { return studentId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPhotoUrl() { return photoUrl; }
    public String getLocation() { return location; }
    public String getStatus() { return status; }
    public String getStaffRemarks() { return staffRemarks; }
    public Timestamp getCreatedAt() { return createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }
}