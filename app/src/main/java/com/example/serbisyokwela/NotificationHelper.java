package com.example.serbisyokwela;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Utility class to create in-app notifications in Firestore.
 * Call these methods from staff actions (approve, reject, resolve, etc.)
 */
public class NotificationHelper {

    /**
     * Create a notification for a request status change.
     *
     * @param studentUserId  The UID of the student who owns the request
     * @param requestId      The Firestore document ID of the request
     * @param documentType   The type of document requested (e.g. "Official Transcript")
     * @param newStatus      The new status (e.g. "Approved", "Rejected")
     * @param staffRemarks   Optional staff remarks (for rejections)
     */
    public static void notifyRequestStatusChanged(String studentUserId,
                                                    String requestId,
                                                    String documentType,
                                                    String newStatus,
                                                    String staffRemarks) {
        if (studentUserId == null || studentUserId.isEmpty()) return;

        String title;
        String message;

        switch (newStatus) {
            case "Approved":
                title = "Request Approved ✅";
                message = "Your request for \"" + documentType + "\" has been approved. You may proceed to claim your document.";
                break;
            case "Rejected":
                title = "Request Rejected ❌";
                message = "Your request for \"" + documentType + "\" has been rejected.";
                if (staffRemarks != null && !staffRemarks.isEmpty()) {
                    message += " Reason: " + staffRemarks;
                }
                break;
            default:
                title = "Request Updated";
                message = "Your request for \"" + documentType + "\" has been updated to " + newStatus + ".";
                break;
        }

        saveNotification(studentUserId, title, message, "request", requestId);
    }

    /**
     * Create a notification for a report status change.
     *
     * @param studentUserId  The UID of the student who submitted the report
     * @param reportId       The Firestore document ID of the report
     * @param reportTitle    The title of the report
     * @param newStatus      The new status (e.g. "Resolved")
     */
    public static void notifyReportStatusChanged(String studentUserId,
                                                  String reportId,
                                                  String reportTitle,
                                                  String newStatus) {
        if (studentUserId == null || studentUserId.isEmpty()) return;

        String title;
        String message;

        if ("Resolved".equalsIgnoreCase(newStatus)) {
            title = "Report Resolved ✅";
            message = "Your reported issue \"" + reportTitle + "\" has been resolved by the staff.";
        } else {
            title = "Report Updated";
            message = "Your reported issue \"" + reportTitle + "\" has been updated to " + newStatus + ".";
        }

        saveNotification(studentUserId, title, message, "report", reportId);
    }

    /**
     * Save a notification document to the "notifications" Firestore collection.
     */
    private static void saveNotification(String userId, String title,
                                          String message, String type,
                                          String referenceId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> notification = new HashMap<>();
        notification.put("userId", userId);
        notification.put("title", title);
        notification.put("message", message);
        notification.put("type", type);
        notification.put("referenceId", referenceId);
        notification.put("read", false);
        notification.put("createdAt", Timestamp.now());

        db.collection("notifications")
                .add(notification)
                .addOnSuccessListener(docRef -> {
                    // Notification saved successfully — no UI feedback needed on staff side
                })
                .addOnFailureListener(e -> {
                    // Silently fail — notification is non-critical
                    android.util.Log.e("NotificationHelper",
                            "Failed to save notification", e);
                });
    }
}
