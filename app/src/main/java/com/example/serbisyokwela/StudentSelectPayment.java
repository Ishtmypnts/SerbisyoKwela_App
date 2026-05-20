package com.example.serbisyokwela;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StudentSelectPayment extends AppCompatActivity {

    // UI Elements
    Spinner spinnerPaymentMethod;
    LinearLayout layoutGcashSection, layoutUploadDefault;
    MaterialCardView cardUploadReceipt;
    ImageView ivReceiptPreview, ivBack;
    TextView tvDocumentLabel, tvDocumentPrice, tvSubtotal;
    TextView tvGcashNumber, tvGcashName;
    MaterialButton btnConfirm;

    // Firebase
    FirebaseAuth mAuth;
    FirebaseFirestore db;
    FirebaseStorage storage;

    // Data from Intent
    String documentType, purpose, additionalInfo;
    int quantity;
    double subtotal;

    // Receipt image
    Uri receiptImageUri = null;
    ActivityResultLauncher<Intent> imagePickerLauncher;

    // Payment method options
    String[] paymentMethods = {"Select Payment Method", "GCash", "Walk-in Payment"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_select_payment);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        // Retrieve data from previous screen (Intent)
        Intent incoming = getIntent();
        documentType = incoming.getStringExtra("documentType");
        quantity = incoming.getIntExtra("quantity", 1);
        purpose = incoming.getStringExtra("purpose");
        additionalInfo = incoming.getStringExtra("additionalInfo");
        subtotal = incoming.getDoubleExtra("subtotal", 0.0);

        // Connect UI Elements
        ivBack = findViewById(R.id.iv_back);
        spinnerPaymentMethod = findViewById(R.id.spinner_payment_method);
        layoutGcashSection = findViewById(R.id.layout_gcash_section);
        layoutUploadDefault = findViewById(R.id.layout_upload_default);
        cardUploadReceipt = findViewById(R.id.card_upload_receipt);
        ivReceiptPreview = findViewById(R.id.iv_receipt_preview);
        tvDocumentLabel = findViewById(R.id.tv_document_label);
        tvDocumentPrice = findViewById(R.id.tv_document_price);
        tvSubtotal = findViewById(R.id.tv_subtotal);
        tvGcashNumber = findViewById(R.id.tv_gcash_number);
        tvGcashName = findViewById(R.id.tv_gcash_name);
        btnConfirm = findViewById(R.id.btn_confirm);

        // Fetch GCash details from Firestore
        db.collection("settings").document("payment_info")
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String gcashName = documentSnapshot.getString("gcashName");
                        String gcashNumber = documentSnapshot.getString("gcashNumber");
                        if (gcashName != null && !gcashName.isEmpty()) tvGcashName.setText(gcashName);
                        if (gcashNumber != null && !gcashNumber.isEmpty()) tvGcashNumber.setText(gcashNumber);
                    }
                });

        // Populate order summary
        populateOrderSummary();

        // Setup Payment Method Spinner
        setupPaymentSpinner();

        // Setup Image Picker (Storage Access Framework)
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {
                        receiptImageUri = result.getData().getData();

                        // Show preview, hide default layout
                        layoutUploadDefault.setVisibility(View.GONE);
                        ivReceiptPreview.setVisibility(View.VISIBLE);
                        ivReceiptPreview.setImageURI(receiptImageUri);
                    }
                }
        );

        // Tap upload card to pick receipt image from gallery
        cardUploadReceipt.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Intent.ACTION_PICK,
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        // Back button
        ivBack.setOnClickListener(v -> finish());

        // Confirm button
        btnConfirm.setOnClickListener(v -> validateAndSubmit());
    }

    /**
     * Populate the order summary card with intent data.
     */
    private void populateOrderSummary() {
        // Format currency with peso sign
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
        currencyFormat.setCurrency(Currency.getInstance("PHP"));

        // Calculate per-unit price
        double unitPrice = (quantity > 0) ? subtotal / quantity : subtotal;

        // Document label (e.g. "Official Transcript")
        tvDocumentLabel.setText(documentType != null ? documentType : "Document");

        // Price label (e.g. "1 x ₱ 150.00")
        String priceText = quantity + " x ₱ " + String.format(Locale.getDefault(), "%.2f", unitPrice);
        tvDocumentPrice.setText(priceText);

        // Subtotal (e.g. "₱ 150.00")
        tvSubtotal.setText("₱ " + String.format(Locale.getDefault(), "%.2f", subtotal));
    }

    /**
     * Setup the payment method spinner with toggle logic.
     */
    private void setupPaymentSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                paymentMethods);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaymentMethod.setAdapter(adapter);

        spinnerPaymentMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = paymentMethods[position];

                if (selected.equals("GCash")) {
                    // Show GCash upload section and info card
                    layoutGcashSection.setVisibility(View.VISIBLE);
                } else {
                    // Hide GCash section for "Walk-in Payment" or default
                    layoutGcashSection.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                layoutGcashSection.setVisibility(View.GONE);
            }
        });
    }

    /**
     * Validate inputs, then submit the request.
     */
    private void validateAndSubmit() {
        String selectedPayment = spinnerPaymentMethod.getSelectedItem().toString();
        View rootView = findViewById(R.id.main);

        // Validate payment method selection
        if (selectedPayment.equals("Select Payment Method")) {
            Snackbar.make(rootView, "Please select a payment method", Snackbar.LENGTH_SHORT).show();
            return;
        }

        // If GCash, validate receipt upload
        if (selectedPayment.equals("GCash") && receiptImageUri == null) {
            Snackbar.make(rootView, "Please upload your GCash receipt", Snackbar.LENGTH_SHORT).show();
            return;
        }

        // Show progress dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Submitting request...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        btnConfirm.setEnabled(false);

        if (selectedPayment.equals("GCash") && receiptImageUri != null) {
            // Upload receipt to Firebase Storage first, then save request
            uploadReceiptThenSave(selectedPayment, progressDialog);
        } else {
            // Walk-in: save request directly (no receipt)
            saveRequestToFirestore(selectedPayment, null, progressDialog);
        }
    }

    /**
     * Upload receipt image to Cloudinary, then save the request.
     */
    private void uploadReceiptThenSave(String paymentMethod, ProgressDialog progressDialog) {
        com.cloudinary.android.MediaManager.get()
                .upload(receiptImageUri)
                .unsigned("serbisyokwela_reports") // Use your Cloudinary upload preset
                .callback(new com.cloudinary.android.callback.UploadCallback() {
                    @Override
                    public void onStart(String requestId) {}

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {}

                    @Override
                    public void onSuccess(String requestId, java.util.Map resultData) {
                        String downloadUri = (String) resultData.get("secure_url");
                        // Run on UI thread since Cloudinary callback might be on background thread
                        runOnUiThread(() -> {
                            saveRequestToFirestore(paymentMethod, downloadUri, progressDialog);
                        });
                    }

                    @Override
                    public void onError(String requestId, com.cloudinary.android.callback.ErrorInfo error) {
                        runOnUiThread(() -> {
                            progressDialog.dismiss();
                            btnConfirm.setEnabled(true);
                            com.google.android.material.snackbar.Snackbar.make(findViewById(R.id.main),
                                    "Receipt upload failed. Please try again.",
                                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
                        });
                    }

                    @Override
                    public void onReschedule(String requestId, com.cloudinary.android.callback.ErrorInfo error) {}
                })
                .dispatch();
    }

    /**
     * Save the full request document to Firestore.
     */
    private void saveRequestToFirestore(String paymentMethod, String receiptUrl,
                                         ProgressDialog progressDialog) {
        String userId = mAuth.getCurrentUser().getUid();

        // Fetch student details first
        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    String studentName = documentSnapshot.getString("name");
                    String studentId = documentSnapshot.getString("studentId");

                    // Build request map
                    Map<String, Object> request = new HashMap<>();
                    request.put("userId", userId);
                    request.put("studentName", studentName);
                    request.put("studentId", studentId);
                    request.put("documentType", documentType);
                    request.put("quantity", quantity);
                    request.put("purpose", purpose);
                    request.put("additionalInfo", additionalInfo != null ? additionalInfo : "");
                    request.put("subtotal", subtotal);
                    request.put("paymentMethod", paymentMethod);
                    request.put("receiptUrl", receiptUrl); // null if Walk-in
                    request.put("status", "Pending");
                    request.put("staffRemarks", "");
                    request.put("createdAt", Timestamp.now());
                    request.put("updatedAt", Timestamp.now());

                    // Save to Firestore
                    db.collection("requests")
                            .add(request)
                            .addOnSuccessListener(documentReference -> {
                                progressDialog.dismiss();

                                // Navigate to Home and show success
                                Intent homeIntent = new Intent(StudentSelectPayment.this,
                                        StudentHomeScreen.class);
                                homeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                homeIntent.putExtra("show_snackbar",
                                        "Request submitted successfully!");
                                startActivity(homeIntent);
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                progressDialog.dismiss();
                                btnConfirm.setEnabled(true);
                                Snackbar.make(findViewById(R.id.main),
                                        "Submission failed. Please try again.",
                                        Snackbar.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    btnConfirm.setEnabled(true);
                    Snackbar.make(findViewById(R.id.main),
                            "Error fetching user data. Please try again.",
                            Snackbar.LENGTH_LONG).show();
                });
    }
}
