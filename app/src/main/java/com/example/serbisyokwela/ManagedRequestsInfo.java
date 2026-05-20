package com.example.serbisyokwela;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ManagedRequestsInfo extends AppCompatActivity {

    ImageButton btnBack;
    TextInputEditText etGcashName, etGcashNumber;
    TextInputEditText etPriceCoe, etPriceCog, etPriceTor, etPriceGoodMoral;
    TextInputEditText etPriceDiploma, etPriceClearance, etPriceId;
    MaterialButton btnSave;

    FirebaseFirestore db;
    private static final String SETTINGS_COLLECTION = "settings";
    private static final String PAYMENT_INFO_DOC = "payment_info";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_managed_requests_info);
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

        db = FirebaseFirestore.getInstance();

        btnBack = findViewById(R.id.btn_back);
        etGcashName = findViewById(R.id.et_gcash_name);
        etGcashNumber = findViewById(R.id.et_gcash_number);
        etPriceCoe = findViewById(R.id.et_price_coe);
        etPriceCog = findViewById(R.id.et_price_cog);
        etPriceTor = findViewById(R.id.et_price_tor);
        etPriceGoodMoral = findViewById(R.id.et_price_good_moral);
        etPriceDiploma = findViewById(R.id.et_price_diploma);
        etPriceClearance = findViewById(R.id.et_price_clearance);
        etPriceId = findViewById(R.id.et_price_id);
        btnSave = findViewById(R.id.btn_save);

        btnBack.setOnClickListener(v -> finish());

        loadSettings();

        btnSave.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
        btnSave.setEnabled(false);
        db.collection(SETTINGS_COLLECTION).document(PAYMENT_INFO_DOC)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    btnSave.setEnabled(true);
                    if (documentSnapshot.exists()) {
                        etGcashName.setText(documentSnapshot.getString("gcashName"));
                        etGcashNumber.setText(documentSnapshot.getString("gcashNumber"));
                        
                        Map<String, Object> prices = (Map<String, Object>) documentSnapshot.get("documentPrices");
                        if (prices != null) {
                            etPriceCoe.setText(String.valueOf(prices.get("Certificate of Enrollment")));
                            etPriceCog.setText(String.valueOf(prices.get("Certificate of Grades")));
                            etPriceTor.setText(String.valueOf(prices.get("Transcript of Records")));
                            etPriceGoodMoral.setText(String.valueOf(prices.get("Good Moral Certificate")));
                            etPriceDiploma.setText(String.valueOf(prices.get("Diploma")));
                            etPriceClearance.setText(String.valueOf(prices.get("Clearance")));
                            etPriceId.setText(String.valueOf(prices.get("Student ID")));
                        }
                    } else {
                        // Default values if not setup yet
                        etPriceCoe.setText("50.0");
                        etPriceCog.setText("75.0");
                        etPriceTor.setText("150.0");
                        etPriceGoodMoral.setText("50.0");
                        etPriceDiploma.setText("200.0");
                        etPriceClearance.setText("30.0");
                        etPriceId.setText("100.0");
                    }
                })
                .addOnFailureListener(e -> {
                    btnSave.setEnabled(true);
                    Toast.makeText(this, "Failed to load settings: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void saveSettings() {
        String gcashName = etGcashName.getText().toString().trim();
        String gcashNumber = etGcashNumber.getText().toString().trim();

        if (gcashName.isEmpty() || gcashNumber.isEmpty()) {
            Toast.makeText(this, "Please fill in GCash details", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Map<String, Object> prices = new HashMap<>();
            prices.put("Certificate of Enrollment", Double.parseDouble(etPriceCoe.getText().toString().trim()));
            prices.put("Certificate of Grades", Double.parseDouble(etPriceCog.getText().toString().trim()));
            prices.put("Transcript of Records", Double.parseDouble(etPriceTor.getText().toString().trim()));
            prices.put("Good Moral Certificate", Double.parseDouble(etPriceGoodMoral.getText().toString().trim()));
            prices.put("Diploma", Double.parseDouble(etPriceDiploma.getText().toString().trim()));
            prices.put("Clearance", Double.parseDouble(etPriceClearance.getText().toString().trim()));
            prices.put("Student ID", Double.parseDouble(etPriceId.getText().toString().trim()));

            Map<String, Object> settings = new HashMap<>();
            settings.put("gcashName", gcashName);
            settings.put("gcashNumber", gcashNumber);
            settings.put("documentPrices", prices);

            btnSave.setEnabled(false);
            btnSave.setText("Saving...");

            db.collection(SETTINGS_COLLECTION).document(PAYMENT_INFO_DOC)
                    .set(settings)
                    .addOnSuccessListener(aVoid -> {
                        btnSave.setEnabled(true);
                        btnSave.setText("Save Settings");
                        Toast.makeText(this, "Settings updated successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSave.setEnabled(true);
                        btnSave.setText("Save Settings");
                        Toast.makeText(this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numbers for prices", Toast.LENGTH_SHORT).show();
        }
    }
}
