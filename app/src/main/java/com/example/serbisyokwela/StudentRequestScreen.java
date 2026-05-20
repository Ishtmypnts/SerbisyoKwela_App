package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class StudentRequestScreen extends AppCompatActivity {

    // UI Elements
    AutoCompleteTextView actvDocumentType;
    TextView tvQuantityValue;
    MaterialCardView btnMinus, btnPlus;
    TextInputEditText etPurpose, etRemarks;
    TextInputLayout tilRemarks;
    MaterialButton btnSubmit;
    MaterialToolbar toolbar;
    LinearLayout navHome, navAc, navStudy, navProgress;

    FirebaseFirestore db;
    Map<String, Double> documentPrices = new HashMap<>();

    // Quantity state
    int quantity = 1;
    static final int MIN_QUANTITY = 1;
    static final int MAX_QUANTITY = 10;

    // Document types dropdown list
    String[] documentTypes = {
            "Certificate of Enrollment",
            "Certificate of Grades",
            "Transcript of Records",
            "Good Moral Certificate",
            "Diploma",
            "Clearance",
            "Student ID"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_request_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            android.view.View scrollView = findViewById(R.id.scroll_view);
            if (scrollView != null) {
                scrollView.setPadding(0, 0, 0, imeInsets.bottom);
                if (scrollView instanceof android.widget.ScrollView) {
                    ((android.widget.ScrollView) scrollView).setClipToPadding(false);
                } else if (scrollView instanceof androidx.core.widget.NestedScrollView) {
                    ((androidx.core.widget.NestedScrollView) scrollView).setClipToPadding(false);
                }

                if (imeInsets.bottom > 0) {
                    scrollView.postDelayed(() -> {
                        android.view.View focused = getCurrentFocus();
                        if (focused != null) {
                            int[] viewCoords = new int[2];
                            focused.getLocationOnScreen(viewCoords);
                            int viewBottom = viewCoords[1] + focused.getHeight();
                            int screenBottom = getResources().getDisplayMetrics().heightPixels - imeInsets.bottom;
                            if (viewBottom > screenBottom) {
                                int scrollAmount = viewBottom - screenBottom + 60;
                                if (scrollView instanceof android.widget.ScrollView) {
                                    ((android.widget.ScrollView) scrollView).smoothScrollBy(0, scrollAmount);
                                } else if (scrollView instanceof androidx.core.widget.NestedScrollView) {
                                    ((androidx.core.widget.NestedScrollView) scrollView).smoothScrollBy(0, scrollAmount);
                                }
                            }
                        }
                    }, 100);
                }
            }
            return insets;
        });

        // Connect UI Elements
        toolbar = findViewById(R.id.toolbar);
        actvDocumentType = findViewById(R.id.actv_document_type);
        tvQuantityValue = findViewById(R.id.tv_quantity_value);
        btnMinus = findViewById(R.id.btn_minus);
        btnPlus = findViewById(R.id.btn_plus);
        etPurpose = findViewById(R.id.et_purpose);
        etRemarks = findViewById(R.id.et_remarks);
        tilRemarks = findViewById(R.id.til_remarks);
        btnSubmit = findViewById(R.id.btn_submit);
        navHome = findViewById(R.id.nav_home);
        navAc = findViewById(R.id.nav_ac);
        navStudy = findViewById(R.id.nav_study);
        navProgress = findViewById(R.id.nav_progress);

        // Toolbar back button
        toolbar.setNavigationOnClickListener(v -> finish());

        // Setup Document Type Dropdown
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                documentTypes
        );
        actvDocumentType.setAdapter(adapter);

        // Listen for document type selection
        actvDocumentType.setOnItemClickListener((parent, view, position, id) -> {
            tilRemarks.setHint("Additional Information");
            etRemarks.setText("");
        });

        // Setup Quantity Selector
        updateQuantityDisplay();

        btnMinus.setOnClickListener(v -> {
            if (quantity > MIN_QUANTITY) {
                quantity--;
                updateQuantityDisplay();
            } else {
                Toast.makeText(this, "Minimum quantity is " + MIN_QUANTITY,
                        Toast.LENGTH_SHORT).show();
            }
        });

        btnPlus.setOnClickListener(v -> {
            if (quantity < MAX_QUANTITY) {
                quantity++;
                updateQuantityDisplay();
            } else {
                Toast.makeText(this, "Maximum quantity is " + MAX_QUANTITY,
                        Toast.LENGTH_SHORT).show();
            }
        });

        // Initialize Firestore and load prices
        db = FirebaseFirestore.getInstance();
        loadDocumentPrices();

        // Submit Button — navigate to payment screen
        btnSubmit.setOnClickListener(v -> {
            String documentType = actvDocumentType.getText().toString().trim();
            String purpose = etPurpose.getText().toString().trim();
            String remarks = etRemarks.getText().toString().trim();

            // Validate inputs
            if (documentType.isEmpty()) {
                Toast.makeText(this,
                        "Please select a document type",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (purpose.isEmpty()) {
                etPurpose.setError("Purpose is required");
                etPurpose.requestFocus();
                return;
            }

            // Calculate subtotal
            double unitPrice = getDocumentPrice(documentType);
            double subtotal = unitPrice * quantity;

            // Navigate to StudentSelectPayment with all data
            Intent intent = new Intent(this, StudentSelectPayment.class);
            intent.putExtra("documentType", documentType);
            intent.putExtra("quantity", quantity);
            intent.putExtra("purpose", purpose);
            intent.putExtra("additionalInfo", remarks);
            intent.putExtra("subtotal", subtotal);
            startActivity(intent);
        });

        // Bottom Navigation
        navHome.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentHomeScreen.class));
            finish();
        });
        navAc.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentMyRequestsScreen.class));
            finish();
        });
        navStudy.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentCampusReportsScreen.class));
            finish();
        });
        navProgress.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentProfile.class));
            finish();
        });
    }

    /**
     * Load document prices from Firestore.
     */
    private void loadDocumentPrices() {
        // Set default prices first
        documentPrices.put("Certificate of Enrollment", 50.00);
        documentPrices.put("Certificate of Grades", 75.00);
        documentPrices.put("Transcript of Records", 150.00);
        documentPrices.put("Good Moral Certificate", 50.00);
        documentPrices.put("Diploma", 200.00);
        documentPrices.put("Clearance", 30.00);
        documentPrices.put("Student ID", 100.00);

        db.collection("settings").document("payment_info")
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Map<String, Object> prices = (Map<String, Object>) documentSnapshot.get("documentPrices");
                        if (prices != null) {
                            for (Map.Entry<String, Object> entry : prices.entrySet()) {
                                try {
                                    documentPrices.put(entry.getKey(), Double.parseDouble(String.valueOf(entry.getValue())));
                                } catch (NumberFormatException ignored) {}
                            }
                        }
                    }
                });
    }

    /**
     * Returns the unit price for a given document type.
     */
    private double getDocumentPrice(String documentType) {
        if (documentPrices.containsKey(documentType)) {
            return documentPrices.get(documentType);
        }
        return 50.00; // Fallback
    }

    /**
     * Update the quantity display text.
     */
    private void updateQuantityDisplay() {
        tvQuantityValue.setText(String.valueOf(quantity));
    }
}