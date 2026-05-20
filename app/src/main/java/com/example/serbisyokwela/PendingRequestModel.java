package com.example.serbisyokwela;

import com.google.firebase.Timestamp;

public class PendingRequestModel {
    String studentName;
    String documentType;
    String status;
    String requestId;
    Timestamp createdAt;

    public PendingRequestModel() {}

    public PendingRequestModel(String studentName, String documentType,
                               String status, String requestId,
                               Timestamp createdAt) {
        this.studentName = studentName;
        this.documentType = documentType;
        this.status = status;
        this.requestId = requestId;
        this.createdAt = createdAt;
    }

    public String getStudentName() { return studentName; }
    public String getDocumentType() { return documentType; }
    public String getStatus() { return status; }
    public String getRequestId() { return requestId; }
    public Timestamp getCreatedAt() { return createdAt; }
}
