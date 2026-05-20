package com.example.serbisyokwela;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LoadingScreen extends AppCompatActivity {

    private ProgressBar progressBar;
    private TextView loadingText;
    private Handler handler = new Handler();
    private int progressStatus = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_loading_screen);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        progressBar = findViewById(R.id.progressBar);
        loadingText = findViewById(R.id.loadingText);

        String[] loadingMessages = {"Initializing...", "Loading...", "Almost ready..."};

        // Update loading text messages every second
        for (int i = 0; i < loadingMessages.length; i++) {
            final int index = i;
            handler.postDelayed(() -> loadingText.setText(loadingMessages[index]), i * 1000);
        }

        // Smooth progress animation
        new Thread(() -> {
            while (progressStatus < 100) {
                progressStatus++;
                handler.post(() -> progressBar.setProgress(progressStatus));
                try {
                    Thread.sleep(30); // Controls speed (3 seconds total = 100 * 30ms)
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

            // When done, transition to LoginScreen
            handler.post(() -> {
                loadingText.setText("Done!");
                Intent intent = new Intent(LoadingScreen.this, LoginScreen.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            });
        }).start();
    }
}