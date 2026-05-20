package com.example.serbisyokwela;

import android.app.Application;

import com.cloudinary.android.MediaManager;
import com.google.firebase.FirebaseApp;

import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialize Firebase
        FirebaseApp.initializeApp(this);

        // Initialize Cloudinary
        Map<String, Object> config = new HashMap<>();
        config.put("cloud_name", "dgisqlg7f");
        MediaManager.init(this, config);
    }
}