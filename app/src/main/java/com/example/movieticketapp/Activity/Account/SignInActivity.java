package com.example.movieticketapp.Activity.Account;

import static android.content.ContentValues.TAG;
import static com.example.movieticketapp.Firebase.FirebaseRequest.mAuth;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.movieticketapp.Activity.HomeActivity;
import com.example.movieticketapp.Firebase.FirebaseRequest;
import com.example.movieticketapp.Model.Users;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;

public class SignInActivity extends AppCompatActivity {

    NetworkChangeListener networkChangeListener = new NetworkChangeListener();

    EditText emailET;
    EditText passwordET;
    Button LoginBtn;
    ImageView GoogleLogin;
    ImageView FacebookLogin;
    TextInputLayout passwordLayout;
    TextInputLayout emailLayout;
    TextView forgotPasswordTv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (getIntent().getBooleanExtra("EXIT", false)) {
            finish();
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.sign_in_screen);

        emailET = findViewById(R.id.EmailET);
        passwordET = findViewById(R.id.PasswordET);
        LoginBtn = findViewById(R.id.LoginBtn);
        GoogleLogin = findViewById(R.id.GoogleLogin);
        FacebookLogin = findViewById(R.id.FacebookLogin);
        forgotPasswordTv = findViewById(R.id.ForgotPassword);
        passwordLayout = findViewById(R.id.layoutPassword);
        emailLayout = findViewById(R.id.emailLayout);
        TextView signUp = findViewById(R.id.SignUp);

        // Ẩn Google/Facebook login UI
        GoogleLogin.setVisibility(View.GONE);
        FacebookLogin.setVisibility(View.GONE);

        LinearLayout layoutElement = findViewById(R.id.SignInLayout);
        layoutElement.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        });

        emailET.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) { emailLayout.setError(null); }
            @Override public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) { emailLayout.setError(""); emailLayout.setHelperText(""); }
            @Override public void afterTextChanged(Editable editable) {}
        });

        passwordET.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) { passwordLayout.setError(null); }
            @Override public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override public void afterTextChanged(Editable editable) {}
        });

        signUp.setOnClickListener(v -> SignUp());

        forgotPasswordTv.setOnClickListener(v -> {
            Dialog layout_dialog = new Dialog(SignInActivity.this);
            layout_dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            layout_dialog.setContentView(R.layout.forgot_password_dialog);
            Window window = layout_dialog.getWindow();
            if (window != null) {
                window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams windowAttribute = window.getAttributes();
                windowAttribute.gravity = Gravity.CENTER;
                window.setAttributes(windowAttribute);
                layout_dialog.show();

                EditText mailEdit = layout_dialog.findViewById(R.id.emailEdit);
                Button cancelBtn = layout_dialog.findViewById(R.id.cancelBtn);
                Button resetBtn = layout_dialog.findViewById(R.id.resetPassBtn);

                resetBtn.setOnClickListener(view -> {
                    String userEmail = mailEdit.getText().toString();
                    if(TextUtils.isEmpty(userEmail) || !Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
                        Toast.makeText(SignInActivity.this, "Enter your email!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    mAuth.sendPasswordResetEmail(userEmail).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(SignInActivity.this, "Check your email!", Toast.LENGTH_SHORT).show();
                            layout_dialog.dismiss();
                        } else {
                            Toast.makeText(SignInActivity.this, "Unable to send, fail!", Toast.LENGTH_SHORT).show();
                        }
                    });
                });

                cancelBtn.setOnClickListener(view -> layout_dialog.dismiss());
            }
        });

        LoginBtn.setOnClickListener(v -> LoginWithEmail());
    }

    void LoginWithEmail() {
        boolean error = false;
        if (emailET.length() == 0) {
            emailLayout.setError("Email is not empty!!!");
            error = true;
        }
        if (passwordET.length() == 0) {
            passwordLayout.setError("Password is not empty!!!");
            error = true;
        }

        if(!error)
            SignIn(emailET.getText().toString(), passwordET.getText().toString());
    }

    void SignIn(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        getUser(user.getUid());
                        updateUI(user);
                    } else {
                        Toast.makeText(SignInActivity.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                        emailLayout.setError("Email or Password is incorrect");
                        passwordLayout.setError("Email or Password is incorrect");
                    }
                });
    }

    private void updateUI(FirebaseUser user) {
        if(user != null) {
            Intent i = new Intent(getApplicationContext(), HomeActivity.class);
            startActivity(i);
        }
    }

    void getUser(String id) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        final DocumentReference docRef = db.collection("Users").document(id);
        docRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) return;
            if (snapshot != null && snapshot.exists()) {
                Users.currentUser = snapshot.toObject(Users.class);
            }
        });
    }

    void SignUp() {
        Intent i = new Intent(getApplicationContext(), SignUpActivity.class);
        startActivity(i);
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkChangeListener, filter);

        FirebaseUser currentUser = mAuth.getCurrentUser();
        updateUI(currentUser);
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(networkChangeListener);
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        View focusedView = getCurrentFocus();
        if (focusedView != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focusedView.getWindowToken(), 0);
            focusedView.clearFocus();
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
    }
}
