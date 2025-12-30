package com.example.movieticketapp.Activity.Account;

import static com.example.movieticketapp.Firebase.FirebaseRequest.mAuth;

import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.cloudinary.android.MediaManager;
import com.example.movieticketapp.Activity.HomeActivity;
import com.example.movieticketapp.Firebase.FirebaseRequest;
import com.example.movieticketapp.Model.Users;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class SplashActivity extends AppCompatActivity {
    NetworkChangeListener networkChangeListener = new NetworkChangeListener();

    @Override
    protected void onStart() {
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkChangeListener, filter);
        super.onStart();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(networkChangeListener);
        super.onStop();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.splash_screen);

        ImageView logo = findViewById(R.id.logo);
        logo.setImageResource(R.drawable.splash_logo);

        FirebaseRequest.mAuth = FirebaseAuth.getInstance();

        // Nếu đã login, lấy user hiện tại
        if (mAuth.getCurrentUser() != null) {
            getUser(mAuth.getCurrentUser().getUid());
        }

        // Khởi tạo Cloudinary
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("cloud_name", "dqbrxq458");
            config.put("secure", true);
            config.put("api_key", "493417362212592");
            config.put("api_secret", "4bJpe28tUtUA4BzhEIuXig3I6d8");
            MediaManager.init(getApplicationContext(), config);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Tạo admin Auth + Firestore mặc định nếu chưa có
        createAdminAccount();

        // Chờ 5 giây rồi chuyển sang màn hình tiếp theo
        new Handler().postDelayed(() -> {
            Intent i;
            SharedPreferences sharedPref = getSharedPreferences("shared_prefs", 0);
            boolean IsUsed = sharedPref.getBoolean(String.valueOf(R.string.CheckUsed), false);

            if (IsUsed) {
                if (mAuth.getCurrentUser() != null) {
                    i = new Intent(SplashActivity.this, HomeActivity.class);
                } else {
                    i = new Intent(SplashActivity.this, SignInActivity.class);
                }
            } else {
                i = new Intent(SplashActivity.this, OnboardingActivity.class);
            }
            startActivity(i);
            finish();
        }, 5000);
    }

    private void getUser(String id) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        final DocumentReference docRef = db.collection("Users").document(id);

        docRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) return;

            if (snapshot != null && snapshot.exists()) {
                Users.currentUser = snapshot.toObject(Users.class);
                Log.d("Splash", "Current user email: " + Users.currentUser.getEmail());
            }
        });
    }

    private void createAdminAccount() {
        String email = "admin@gmail.com";
        String password = "admin123";

        mAuth.fetchSignInMethodsForEmail(email).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                boolean isNewUser = task.getResult().getSignInMethods().isEmpty();
                if (isNewUser) {
                    // Tạo tài khoản Auth mới
                    mAuth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener(authResult -> {
                                String uid = authResult.getUser().getUid();
                                Log.d("Splash", "Admin Auth created with UID: " + uid);
                                // Tạo document admin trong Firestore
                                createAdminDocument(uid, email);
                            })
                            .addOnFailureListener(e -> Log.e("Splash", "Failed to create admin Auth", e));
                } else {
                    Log.d("Splash", "Admin email already exists, checking Firestore...");
                    // Nếu Auth đã có, kiểm tra Firestore
                    createAdminDocumentIfMissing("admin_default_id", email);
                }
            }
        });
    }

    private void createAdminDocument(String uid, String email) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Users adminUser = new Users(
                uid,
                "Admin",
                email,
                0,
                "admin",
                "https://i.imgur.com/yourAdminAvatar.png",
                new ArrayList<>(),
                new ArrayList<>()
        );

        db.collection("Users").document(uid)
                .set(adminUser.toJson())
                .addOnSuccessListener(aVoid -> Log.d("Splash", "Admin document created"))
                .addOnFailureListener(e -> Log.e("Splash", "Failed to create admin doc", e));
    }

    private void createAdminDocumentIfMissing(String uid, String email) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference adminRef = db.collection("Users").document(uid);
        adminRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (!task.getResult().exists()) {
                    createAdminDocument(uid, email);
                } else {
                    Log.d("Splash", "Admin document already exists");
                }
            }
        });
    }
}
