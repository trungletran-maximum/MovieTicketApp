package com.example.movieticketapp.Activity.Account;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Uri;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.example.movieticketapp.Firebase.FirebaseRequest;
import com.example.movieticketapp.Model.Users;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;

public class SignUpActivity extends AppCompatActivity {

    // ===== TEST MODE =====
    private static final boolean TEST_MODE = false;

    NetworkChangeListener networkChangeListener = new NetworkChangeListener();

    StorageReference storageReference = FirebaseStorage.getInstance().getReference();

    EditText fullNameET, emailET, passwordET, confirmPasswordET;
    TextInputLayout nameLayout, emailLayout, passwordLayout, confirmPasswordLayout;

    Uri avataUri = null;
    String avatarUrl;
    String fullname;

    @Override
    protected void onStart() {
        registerReceiver(networkChangeListener,
                new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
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
        setContentView(R.layout.sign_up_screen);

        ImageView addImage = findViewById(R.id.addimage);
        ImageView avatar = findViewById(R.id.avatarprofile);

        fullNameET = findViewById(R.id.fullname);
        emailET = findViewById(R.id.emailaddress);
        passwordET = findViewById(R.id.password);
        confirmPasswordET = findViewById(R.id.confirmpassword);

        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.layoutPassword);
        confirmPasswordLayout = findViewById(R.id.layoutConfirmPassword);

        ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
                registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                    if (uri != null) {
                        avatar.setImageURI(uri);
                        avataUri = uri;
                    }
                });

        addImage.setOnClickListener(v ->
                pickMedia.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build())
        );

        findViewById(R.id.backbutton).setOnClickListener(v -> finish());

        LinearLayout layout = findViewById(R.id.SignUpLayout);
        layout.setOnClickListener(v -> {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        });

        Button signUpBtn = findViewById(R.id.SignUpBtn);
        signUpBtn.setOnClickListener(v -> handleSignUp());
    }

    private void handleSignUp() {
        boolean error = false;

        if (fullNameET.length() == 0) {
            nameLayout.setError("Full Name is not empty!!!");
            error = true;
        } else nameLayout.setError(null);

        if (emailET.length() == 0) {
            emailLayout.setError("Email is not empty!!!");
            error = true;
        } else emailLayout.setError(null);

        if (passwordET.length() < 6) {
            passwordLayout.setError("Password >= 6 characters");
            error = true;
        } else passwordLayout.setError(null);

        if (!confirmPasswordET.getText().toString()
                .equals(passwordET.getText().toString())) {
            confirmPasswordLayout.setError("Password not match");
            error = true;
        } else confirmPasswordLayout.setError(null);

        if (error) return;

        fullname = fullNameET.getText().toString();

        String email = emailET.getText().toString();

        // ===== TEST MODE: AUTO CHANGE EMAIL =====
        if (TEST_MODE) {
            String[] parts = email.split("@");
            email = parts[0] + "+" + System.currentTimeMillis() + "@" + parts[1];
        }

        if (avataUri != null) {
            uploadAvatarThenCreate(email);
        } else {
            CreateUser(email, passwordET.getText().toString(), fullname, null);
        }
    }

    private void uploadAvatarThenCreate(String email) {
        String name = System.currentTimeMillis() + ".jpg";
        storageReference = storageReference.child(name);

        storageReference.putFile(avataUri)
                .continueWithTask(task -> storageReference.getDownloadUrl())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        CreateUser(email, passwordET.getText().toString(),
                                fullname, task.getResult().toString());
                    }
                });
    }

    void CreateUser(String email, String password, String name, @Nullable String url) {

        String avatar = (url == null)
                ? "https://firebasestorage.googleapis.com/v0/b/movie-ticket-app-0.appspot.com/o/avatar.png"
                : url;

        FirebaseRequest.mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {

                        FirebaseUser user = FirebaseRequest.mAuth.getCurrentUser();

                        UserProfileChangeRequest profile =
                                new UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .setPhotoUri(Uri.parse(avatar))
                                        .build();

                        user.updateProfile(profile);

                        Users u = new Users(
                                user.getUid(),
                                name,
                                email,
                                0,
                                "user",
                                avatar,
                                new ArrayList<>(),
                                new ArrayList<>()
                        );

                        FirebaseRequest.database.collection("Users")
                                .document(user.getUid())
                                .set(u.toJson());

                        Users.currentUser = u;

                        startActivity(new Intent(this,
                                ConfirmationProfileActivity.class));
                    } else {
                        Toast.makeText(this,
                                "Create failed (ignored – test mode)",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
