package com.example.movieticketapp.Activity.Booking;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.drawable.ColorDrawable;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.movieticketapp.Adapter.CinameNameAdapter;
import com.example.movieticketapp.Adapter.Helper;
import com.example.movieticketapp.Adapter.TimeBookedAdapter;
import com.example.movieticketapp.Firebase.FirebaseRequest;
import com.example.movieticketapp.Model.Cinema;
import com.example.movieticketapp.Model.City;
import com.example.movieticketapp.Model.FilmModel;
import com.example.movieticketapp.Model.InforBooked;
import com.example.movieticketapp.Model.ShowTime;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class BookedActivity extends AppCompatActivity {

    NetworkChangeListener networkChangeListener = new NetworkChangeListener();
    private List<String> listCity;
    private AutoCompleteTextView countryAutoTv;
    private RecyclerView dayRecycleView;
    private FirebaseFirestore firestore;
    private ListView cinemaLv;
    private ImageButton nextBtn;
    private TextView nameFilmTv;
    private FilmModel selectedFilm;
    private Button backBtn;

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
        setContentView(R.layout.activity_booked);

        backBtn = findViewById(R.id.backbutton);
        firestore = FirebaseFirestore.getInstance();
        countryAutoTv = findViewById(R.id.countryAutoTv);

        // 🔥 CHỈ THÊM DÒNG NÀY – KHÔNG SỬA GÌ KHÁC
        countryAutoTv.setInputType(0);

        listCity = new ArrayList<>();
        updateShowtimeValid();
        loadListCity();

        try {
            if (ContextCompat.checkSelfPermission(
                    getApplicationContext(),
                    android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION},
                        101
                );
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        dayRecycleView = findViewById(R.id.dayRecycleView);
        Calendar calendar = Calendar.getInstance();

        String[] dateName = {"Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"};
        List<String> listDate = new ArrayList<>();
        List<String> listTime = new ArrayList<>();

        Intent intent = getIntent();
        selectedFilm = intent.getParcelableExtra("selectedFilm");

        int countDate = calendar.get(Calendar.DAY_OF_WEEK);
        int countTime = calendar.get(Calendar.DATE);
        int dayOfMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < 13; i++) {
            if (countDate > 6) countDate -= 7;
            if (countTime > dayOfMonth) countTime = 1;

            listDate.add(dateName[countDate]);
            listTime.add(String.valueOf(countTime));
            countDate++;
            countTime++;
        }

        cinemaLv = findViewById(R.id.cinemaLv);

        dayRecycleView.setAdapter(
                new TimeBookedAdapter(
                        listDate,
                        listTime,
                        null,
                        null,
                        null,
                        cinemaLv,
                        BookedActivity.this
                )
        );

        dayRecycleView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        );

        nameFilmTv = findViewById(R.id.nameFilmtv);
        nameFilmTv.setText(selectedFilm.getName());

        nextBtn = findViewById(R.id.btnNext);
        nextBtn.setOnClickListener(view -> {
            if (!InforBooked.getInstance().isTimeSelected
                    || !InforBooked.getInstance().isDateSelected
                    || !InforBooked.getInstance().isCitySelected) {

                Toast.makeText(
                        BookedActivity.this,
                        "Please choose time and date!",
                        Toast.LENGTH_SHORT
                ).show();
            } else {
                Intent i = new Intent(BookedActivity.this, BookSeatActivity.class);
                i.putExtra("selectedFilm", selectedFilm);
                i.putExtra("cinema", (Parcelable) InforBooked.getInstance().cinema);
                i.putExtra("dateBooked", InforBooked.getInstance().dateBooked);
                i.putExtra("timeBooked", InforBooked.getInstance().timeBooked);
                startActivity(i);
            }
        });

        backBtn.setOnClickListener(view -> {
            InforBooked.getInstance().isDateSelected = false;
            InforBooked.getInstance().isTimeSelected = false;
            InforBooked.getInstance().isCitySelected = false;
            InforBooked.getInstance().timeBooked = "";
            InforBooked.getInstance().prevPosition = -1;
            finish();
        });
    }

    void loadListCity() {
        firestore.collection("City").get().addOnSuccessListener(queryDocumentSnapshots -> {

            List<City> list = new ArrayList<>();
            listCity.clear();

            if (!queryDocumentSnapshots.isEmpty()) {

                for (DocumentSnapshot doc : queryDocumentSnapshots) {
                    City city = doc.toObject(City.class);
                    list.add(city);
                    listCity.add(doc.getString("Name"));
                }

                ArrayAdapter<String> adapter =
                        new ArrayAdapter<>(this, R.layout.country_item, listCity);

                countryAutoTv.setAdapter(adapter);
                countryAutoTv.setDropDownBackgroundDrawable(
                        new ColorDrawable(getResources().getColor(R.color.dark_background_1))
                );
                countryAutoTv.setThreshold(0);

                countryAutoTv.setOnTouchListener((v, event) -> {
                    if (event.getAction() == MotionEvent.ACTION_DOWN) {
                        countryAutoTv.showDropDown();
                    }
                    return false;
                });

                countryAutoTv.setOnItemClickListener((adapterView, view, i, l) -> {

                    InforBooked.getInstance().isCitySelected = true;
                    List<Cinema> listCinema = new ArrayList<>();

                    FirebaseRequest.database.collection("Cinema")
                            .get()
                            .addOnSuccessListener(querySnapshots -> {

                                for (DocumentSnapshot doc : querySnapshots) {
                                    if (doc.get("CityID").equals(list.get(i).getID())) {
                                        listCinema.add(doc.toObject(Cinema.class));
                                    }
                                }

                                cinemaLv.setAdapter(
                                        new CinameNameAdapter(
                                                BookedActivity.this,
                                                R.layout.cinema_booked_item,
                                                listCinema,
                                                selectedFilm
                                        )
                                );
                            });
                });
            }
        });
    }

    @Override
    public void onBackPressed() {
        InforBooked.getInstance().isDateSelected = false;
        InforBooked.getInstance().isTimeSelected = false;
        InforBooked.getInstance().isCitySelected = false;
        InforBooked.getInstance().timeBooked = "";
        InforBooked.getInstance().prevPosition = -1;
        super.onBackPressed();
    }

    void updateShowtimeValid() {
        Calendar calendar = Calendar.getInstance();
        Date date = calendar.getTime();

        FirebaseRequest.database.collection("Showtime")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        ShowTime showTime = doc.toObject(ShowTime.class);
                        if (showTime.getTimeBooked().toDate().before(date)) {
                            FirebaseRequest.database
                                    .collection("Showtime")
                                    .document(doc.getId())
                                    .delete();
                        }
                    }
                });
    }
}
