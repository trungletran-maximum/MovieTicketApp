package com.example.movieticketapp.Activity.Cinema;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.LinearLayoutCompat;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.example.movieticketapp.Model.Cinema;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.makeramen.roundedimageview.RoundedImageView;
import com.squareup.picasso.Picasso;

import java.util.UUID;

public class AddCinemaActivity extends AppCompatActivity {

    NetworkChangeListener networkChangeListener = new NetworkChangeListener();

    private EditText nameCinema, hotline, priceCinema, addressCinema;
    private RoundedImageView imageCinema;
    private Button confirmBtn, cancelBtn, backBtn;
    private LinearLayout addCinemaLayout;

    private Uri filePath;
    private boolean isSetImage = false;

    private String cityID;
    private String imgPath;          // path tren Firebase Storage
    private Cinema cinemaEdit;

    StorageReference storageReference = FirebaseStorage.getInstance().getReference();

    // ================= IMAGE PICKER =================
    ActivityResultLauncher<Intent> activityLauch =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result.getResultCode() == Activity.RESULT_OK) {
                                Intent data = result.getData();
                                if (data != null && data.getData() != null) {
                                    filePath = data.getData();
                                    imageCinema.setImageURI(filePath);
                                    isSetImage = true;

                                    // tao path moi
                                    imgPath = "cinemas/" + UUID.randomUUID().toString() + ".jpg";
                                    addCinemaLayout.setVisibility(View.GONE);
                                }
                            }
                        }
                    });

    // ================= LIFE CYCLE =================
    @Override
    protected void onStart() {
        super.onStart();
        registerReceiver(networkChangeListener,
                new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(networkChangeListener);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_cinema);

        initValue();
        updateImage();

        Intent intent = getIntent();
        cityID = intent.getStringExtra("cityID");
        cinemaEdit = intent.getParcelableExtra("cinema");

        LinearLayoutCompat layoutElement = findViewById(R.id.LinerLayout);
        layoutElement.setOnClickListener(v -> {
            InputMethodManager imm =
                    (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        });

        backBtn.setOnClickListener(v -> finish());
        cancelBtn.setOnClickListener(v -> finish());

        confirmBtn.setOnClickListener(v -> createCinemaInfo());

        // ====== EDIT MODE ======
        if (cinemaEdit != null) {
            nameCinema.setText(cinemaEdit.getName());
            hotline.setText(cinemaEdit.getHotline());
            priceCinema.setText(String.valueOf(cinemaEdit.getPrice()));
            addressCinema.setText(cinemaEdit.getAddress());

            Picasso.get().load(cinemaEdit.getImage()).into(imageCinema);

            isSetImage = true;
            imgPath = null; // KHONG upload neu khong chon anh moi
            addCinemaLayout.setVisibility(View.GONE);
        }
    }

    // ================= INIT =================
    void initValue() {
        nameCinema = findViewById(R.id.cinemaNameEt);
        imageCinema = findViewById(R.id.cinemaImage);
        hotline = findViewById(R.id.hotLineEt);
        confirmBtn = findViewById(R.id.confirmBtn);
        cancelBtn = findViewById(R.id.cancelBtn);
        addCinemaLayout = findViewById(R.id.addCinemaLayout);
        priceCinema = findViewById(R.id.priceEt);
        addressCinema = findViewById(R.id.addressEt);
        backBtn = findViewById(R.id.backbutton);
    }

    // ================= IMAGE PICK =================
    void updateImage() {
        addCinemaLayout.setOnClickListener(v -> openGallery());
        imageCinema.setOnClickListener(v -> openGallery());
    }

    void openGallery() {
        Intent imageIntent = new Intent(Intent.ACTION_PICK);
        imageIntent.setData(MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        activityLauch.launch(imageIntent);
    }

    // ================= CREATE / EDIT CINEMA =================
    void createCinemaInfo() {
        String name = nameCinema.getText().toString().trim();
        String phone = hotline.getText().toString().trim();
        String price = priceCinema.getText().toString().trim();
        String address = addressCinema.getText().toString().trim();

        if (name.isEmpty() || phone.isEmpty() || price.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "Please type full information!", Toast.LENGTH_SHORT).show();
            return;
        }

        confirmBtn.setEnabled(false);

        // ===== upload anh MOI neu co =====
        if (filePath != null && imgPath != null) {
            StorageReference ref = storageReference.child(imgPath);
            UploadTask uploadTask = ref.putFile(filePath);

            uploadTask.continueWithTask(task -> {
                if (!task.isSuccessful()) throw task.getException();
                return ref.getDownloadUrl();
            }).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    saveCinema(task.getResult().toString());
                } else {
                    confirmBtn.setEnabled(true);
                    Toast.makeText(this, "Upload image failed", Toast.LENGTH_SHORT).show();
                }
            });
        }
        // ===== khong co anh =====
        else {
            String defaultImage = cinemaEdit != null ? cinemaEdit.getImage() : null;
            saveCinema(defaultImage);
        }
    }

    // ================= SAVE FIRESTORE =================
    void saveCinema(String imageUrl) {
        CollectionReference cinemaCollection =
                FirebaseFirestore.getInstance().collection("Cinema");

        DocumentReference doc;
        if (cinemaEdit == null) {
            doc = cinemaCollection.document();
        } else {
            doc = cinemaCollection.document(cinemaEdit.getCinemaID());
        }

        Cinema cinema = new Cinema(
                doc.getId(),
                cityID,
                nameCinema.getText().toString(),
                addressCinema.getText().toString(),
                Integer.parseInt(priceCinema.getText().toString()),
                hotline.getText().toString(),
                imageUrl // null nếu không chọn ảnh
        );

        doc.set(cinema.toJson()).addOnSuccessListener(unused -> finish());
    }
}
