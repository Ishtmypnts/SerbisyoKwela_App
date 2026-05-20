package com.example.serbisyokwela;

public class RequestModel {
    String documentType, status, studentName, studentId, requestId, purpose;
    String additionalInfo, paymentMethod, course, receiptUrl;
    double subtotal;
    int quantity;
    com.google.firebase.Timestamp createdAt;

    public RequestModel() {}

    public String getDocumentType() { return documentType; }
    public String getStatus() { return status; }
    public String getStudentName() { return studentName; }
    public String getStudentId() { return studentId; }
    public String getRequestId() { return requestId; }
    public String getPurpose() { return purpose; }
    public String getAdditionalInfo() { return additionalInfo; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getCourse() { return course; }
    public String getReceiptUrl() { return receiptUrl; }
    public double getSubtotal() { return subtotal; }
    public int getQuantity() { return quantity; }
    public com.google.firebase.Timestamp getCreatedAt() { return createdAt; }
}