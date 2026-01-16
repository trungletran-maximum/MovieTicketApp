package com.example.movieticketapp.Activity.Booking;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.movieticketapp.Activity.Discount.DiscountViewAll;
import com.example.movieticketapp.Firebase.FirebaseRequest;
import com.example.movieticketapp.Adapter.MovieCheckoutAdapter;
import com.example.movieticketapp.Model.CheckoutFilmModel;
import com.example.movieticketapp.Model.Cinema;
import com.example.movieticketapp.Model.FilmModel;
import com.example.movieticketapp.Model.InforBooked;
import com.example.movieticketapp.Model.Service;
import com.example.movieticketapp.Model.ServiceInTicket;
import com.example.movieticketapp.Model.Ticket;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class CheckoutWalletEnoughActivity extends AppCompatActivity {

    NetworkChangeListener networkChangeListener = new NetworkChangeListener();

    ImageView BtnBack;
    Button BtnCheckOut, selectVoucherBtn;

    TextView totalTv, cinemaNameTv, dateTimeTv, seatTv, priceTv;
    TextView yourWallet, idOrder, selectTv;
    TextView weekendNote; // ✅ thêm ghi chú cuối tuần

    LinearLayout checkoutInfo, checkoutinforView;
    ListView movieInfoView;

    FilmModel film;
    Cinema cinema;

    double total;
    String date, timeBooked, listSeat, price;
    String[] listDate;

    List<ServiceInTicket> listService;
    List<String> seats;

    MovieCheckoutAdapter adapter;
    ArrayList<CheckoutFilmModel> movie = new ArrayList<>();

    private String idDiscount;

    ActivityResultLauncher<Intent> startForResult =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result != null && result.getResultCode() == RESULT_OK && result.getData() != null) {
                                double newTotal = result.getData().getDoubleExtra("total", 0);
                                String name = result.getData().getStringExtra("nameDiscount");
                                idDiscount = result.getData().getStringExtra("idDiscount");

                                selectTv.setVisibility(View.GONE);
                                selectVoucherBtn.setText(name);
                                totalTv.setText(Math.round(newTotal) + " VNĐ");
                            }
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.checkout_wallet_enough_screen);

        // ===== findViewById (GIỮ NGUYÊN) =====
        BtnBack = findViewById(R.id.btnBack);
        BtnCheckOut = findViewById(R.id.btnCheckout);

        totalTv = findViewById(R.id.TotalValue);
        cinemaNameTv = findViewById(R.id.CinemaValue);
        dateTimeTv = findViewById(R.id.DateTimeValue);
        priceTv = findViewById(R.id.PriceValue);
        seatTv = findViewById(R.id.SeatNumberValue);
        yourWallet = findViewById(R.id.YourWalletValue);
        idOrder = findViewById(R.id.IDOrderValue);

        selectVoucherBtn = findViewById(R.id.selectVoucherBtn);
        selectTv = findViewById(R.id.selectTv);

        movieInfoView = findViewById(R.id.movieInfoView);
        checkoutinforView = findViewById(R.id.checkoutinfo);
        checkoutInfo = findViewById(R.id.infoLayout);

        weekendNote = findViewById(R.id.weekendNote); // ✅ thêm

        selectVoucherBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, DiscountViewAll.class);
            intent.putExtra("total", total);
            startForResult.launch(intent);
        });

        FirebaseRequest.database.collection("Users")
                .document(FirebaseRequest.mAuth.getUid())
                .get()
                .addOnCompleteListener(task -> {
                    DocumentSnapshot doc = task.getResult();
                    yourWallet.setText(String.valueOf(doc.get("Wallet")));
                });

        // ===== nhận dữ liệu =====
        Bundle bundle = getIntent().getExtras();
        listService = (List<ServiceInTicket>) bundle.getSerializable("listService");
        addServiceToLayout();

        film = bundle.getParcelable("selectedFilm");
        cinema = bundle.getParcelable("cinema");

        cinemaNameTv.setText(cinema.getName());

        date = bundle.getString("dateBooked");
        timeBooked = bundle.getString("timeBooked");

        listDate = date.split("\n");
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat month_date = new SimpleDateFormat("MMM", Locale.ENGLISH);
        String month_name = month_date.format(cal.getTime());

        dateTimeTv.setText(listDate[0] + " " + month_name + " " + listDate[1] + ", " + timeBooked);

        seats = bundle.getStringArrayList("seats");
        listSeat = "";

        for (int i = 0; i < seats.size(); i++) {
            listSeat += seats.get(i);
            if (i != seats.size() - 1) listSeat += ", ";
        }

        price = bundle.getString("price");

        // ===== LOGIC GIÁ (CHỈ THÊM ĐOẠN NÀY) =====
        total = Integer.parseInt(price) + Integer.parseInt(bundle.getString("total service"));

        if (isWeekendFromDate(date)) {
            total = total * 1.1; // tăng 10%
            weekendNote.setVisibility(View.VISIBLE);
        }

        int initPrice = Integer.parseInt(price) / seats.size();
        priceTv.setText(initPrice + " x " + seats.size());
        seatTv.setText(listSeat);
        totalTv.setText(Math.round(total) + " VNĐ");

        movie.add(new CheckoutFilmModel(
                film.getName(),
                film.getVote(),
                film.getGenre(),
                film.getDurationTime(),
                film.getPosterImage()
        ));

        adapter = new MovieCheckoutAdapter(this, R.layout.checkout_movie_view, movie);
        movieInfoView.setAdapter(adapter);

        BtnBack.setOnClickListener(v -> finish());

        // ===== CHECKOUT (GIỮ NGUYÊN 100%) =====
        BtnCheckOut.setOnClickListener(v -> {
            FirebaseRequest.database.collection("Users")
                    .document(FirebaseRequest.mAuth.getUid())
                    .get()
                    .addOnCompleteListener(task -> {
                        DocumentSnapshot doc = task.getResult();
                        int wallet = Integer.parseInt(String.valueOf(doc.get("Wallet")));

                        if (Math.round(total) <= wallet) {
                            wallet -= Math.round(total);
                            FirebaseRequest.database.collection("Users")
                                    .document(FirebaseRequest.mAuth.getUid())
                                    .update("Wallet", wallet);

                            FirebaseRequest.database.collection("Showtime")
                                    .get()
                                    .addOnSuccessListener(query -> {
                                        for (DocumentSnapshot d : query) {
                                            Timestamp time = d.getTimestamp("timeBooked");
                                            DateFormat df = new SimpleDateFormat("EEE\nd", Locale.ENGLISH);
                                            DateFormat tf = new SimpleDateFormat("HH:mm", Locale.ENGLISH);

                                            if (d.get("cinemaID").toString().equals(cinema.getCinemaID())
                                                    && d.get("filmID").toString().equals(film.getId())
                                                    && tf.format(time.toDate()).equals(timeBooked)
                                                    && df.format(time.toDate()).equals(date)) {

                                                List<String> booked = (List<String>) d.get("bookedSeat");
                                                booked.addAll(seats);
                                                d.getReference().update("bookedSeat", booked);

                                                DocumentReference ticketDoc =
                                                        FirebaseRequest.database.collection("Ticket").document();

                                                Ticket ticket = new Ticket(
                                                        time,
                                                        cinema.getCinemaID(),
                                                        listSeat,
                                                        Math.round(total) + " VNĐ",
                                                        idOrder.getText().toString(),
                                                        film.getId(),
                                                        FirebaseRequest.mAuth.getUid(),
                                                        idDiscount == null ? "" : idDiscount,
                                                        ticketDoc.getId()
                                                );

                                                ticketDoc.set(ticket);
                                                addServiceToDb(ticketDoc);
                                            }
                                        }
                                    });

                            InforBooked.getInstance().isCitySelected = false;
                            InforBooked.getInstance().isDateSelected = false;
                            InforBooked.getInstance().timeBooked = "";

                            startActivity(new Intent(this, SuccessCheckoutActivity.class));
                        } else {
                            Toast.makeText(this, "Your wallet is not enough!", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    // ===== HÀM CHECK CUỐI TUẦN =====
    boolean isWeekendFromDate(String dateStr) {
        try {
            String[] parts = dateStr.split("\n");
            String dayName = parts[0];
            return dayName.equalsIgnoreCase("Sat") || dayName.equalsIgnoreCase("Sun");
        } catch (Exception e) {
            return false;
        }
    }

    void addServiceToDb(DocumentReference doc) {
        CollectionReference serviceRef = doc.collection("ServiceInTicket");
        for (ServiceInTicket s : listService) {
            serviceRef.document().set(s);
        }
    }

    void addServiceToLayout() {
        for (ServiceInTicket s : listService) {
            View v = LayoutInflater.from(this).inflate(R.layout.service_ticket_item, null);
            TextView name = v.findViewById(R.id.name);
            TextView value = v.findViewById(R.id.value);

            FirebaseRequest.database.collection("Service")
                    .document(s.getServiceID())
                    .get()
                    .addOnSuccessListener(doc -> {
                        Service service = doc.toObject(Service.class);
                        name.setText(service.getDetail());
                        value.setText(service.getPrice() + " x " + s.getCount());
                    });

            checkoutInfo.addView(v);
        }
    }
}
