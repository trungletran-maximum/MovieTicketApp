package com.example.movieticketapp.Activity;

import static android.content.ContentValues.TAG;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.movieticketapp.Activity.Account.AccountActivity;
import com.example.movieticketapp.Activity.City.AddCityActivity;
import com.example.movieticketapp.Activity.City.CityViewAllActivity;
import com.example.movieticketapp.Activity.Discount.AddDiscount;
import com.example.movieticketapp.Activity.Discount.DiscountViewAll;
import com.example.movieticketapp.Activity.Movie.SearchActivity;
import com.example.movieticketapp.Activity.Movie.ViewAllActivity;
import com.example.movieticketapp.Activity.Notification.NotificationActivity;
import com.example.movieticketapp.Activity.Report.ReportActivity;
import com.example.movieticketapp.Activity.Ticket.Service.AddService;
import com.example.movieticketapp.Activity.Ticket.Service.ServiceViewAll;
import com.example.movieticketapp.Activity.Ticket.MyTicketAllActivity;
import com.example.movieticketapp.Activity.Wallet.MyWalletActivity;
import com.example.movieticketapp.Adapter.CityAdapter;
import com.example.movieticketapp.Adapter.ListTypeAdapter;
import com.example.movieticketapp.Adapter.PromotionAdapter;
import com.example.movieticketapp.Adapter.ServiceAdapter;
import com.example.movieticketapp.Firebase.FirebaseRequest;
import com.example.movieticketapp.Model.City;
import com.example.movieticketapp.Model.Discount;
import com.example.movieticketapp.Model.Service;
import com.example.movieticketapp.Model.UserAndDiscount;
import com.example.movieticketapp.Model.Users;
import com.example.movieticketapp.NetworkChangeListener;
import com.example.movieticketapp.R;
import com.example.movieticketapp.databinding.HomeScreenBinding;

import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    NetworkChangeListener networkChangeListener = new NetworkChangeListener();

    private RecyclerView typeListView;
    private RecyclerView promotionView;
    private SearchView searchView;
    private HomeScreenBinding binding;

    private ImageView accountImage;
    private ImageView addDiscount;
    private ImageView addService;
    private ImageView addCity;

    private RecyclerView serviceView;
    private RecyclerView cityView;

    private ConstraintLayout serviceHeader;
    private ConstraintLayout cityHeader;

    private TextView viewAllPlayingBtn;
    private TextView viewAllComingBtn;
    private TextView viewExpiredBtn;
    private TextView viewAllCity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = HomeScreenBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String[] listType = {"All", "Horror", "Action", "Drama", "War", "Comedy", "Crime"};

        accountImage = findViewById(R.id.accountImage);
        addDiscount = findViewById(R.id.AddDiscount);
        addService = findViewById(R.id.AddService);
        addCity = findViewById(R.id.addCity);

        promotionView = findViewById(R.id.promotionView);
        serviceView = findViewById(R.id.ServiceView);
        cityView = findViewById(R.id.cityView);

        serviceHeader = findViewById(R.id.ServiceHeader);
        cityHeader = findViewById(R.id.cityHeader);

        searchView = findViewById(R.id.searchField);
        viewAllPlayingBtn = findViewById(R.id.viewAllPlayingBtn);
        viewAllComingBtn = findViewById(R.id.viewAllComingBtn);
        viewExpiredBtn = findViewById(R.id.viewAllExpiredBtn);
        viewAllCity = findViewById(R.id.cityViewAll);

        checkTypeUser(); // ✅ GIỮ NGUYÊN VỊ TRÍ GỌI

        typeListView = findViewById(R.id.listTypeMovie);
        typeListView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        );
        typeListView.setAdapter(new ListTypeAdapter(this, listType));

        searchView.setOnQueryTextFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                startActivity(new Intent(this, SearchActivity.class));
            }
        });

        FirebaseRequest.database.collection("Users")
                .document(FirebaseRequest.mAuth.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    Users user = doc.toObject(Users.class);
                    if (user != null) {
                        Picasso.get().load(user.getAvatar()).into(accountImage);
                    }
                });

        accountImage.setOnClickListener(v ->
                startActivity(new Intent(this, AccountActivity.class)));

        addDiscount.setOnClickListener(v ->
                startActivity(new Intent(this, AddDiscount.class)));

        addService.setOnClickListener(v ->
                startActivity(new Intent(this, AddService.class)));

        addCity.setOnClickListener(v ->
                startActivity(new Intent(this, AddCityActivity.class)));

        binding.DiscountViewAll.setOnClickListener(v ->
                startActivity(new Intent(this, DiscountViewAll.class)));

        binding.ServiceViewAll.setOnClickListener(v ->
                startActivity(new Intent(this, ServiceViewAll.class)));

        viewAllCity.setOnClickListener(v ->
                startActivity(new Intent(this, CityViewAllActivity.class)));

        viewAllPlayingBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, ViewAllActivity.class);
            i.putExtra("status", "playing");
            startActivity(i);
        });

        viewAllComingBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, ViewAllActivity.class);
            i.putExtra("status", "coming");
            startActivity(i);
        });

        viewExpiredBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, ViewAllActivity.class);
            i.putExtra("status", "expired");
            startActivity(i);
        });

        // ===== Add BottomNavigationView listener =====
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            switch (item.getItemId()) {
                case R.id.walletPage:
                    startActivity(new Intent(HomeActivity.this, MyWalletActivity.class));
                    return true;
                case R.id.ticketPage:
                    startActivity(new Intent(HomeActivity.this, MyTicketAllActivity.class));
                    return true;
                case R.id.ReportPage:
                    startActivity(new Intent(HomeActivity.this, ReportActivity.class));
                    return true;
                default:
                    return false;
            }
        });

        GetDiscounts();
    }

    // ===================== ADMIN / USER UI =====================

    private void showAdminUI() {
        addDiscount.setVisibility(View.VISIBLE);
        addService.setVisibility(View.VISIBLE);
        addCity.setVisibility(View.VISIBLE);

        serviceHeader.setVisibility(View.VISIBLE);
        cityHeader.setVisibility(View.VISIBLE);
        serviceView.setVisibility(View.VISIBLE);
        cityView.setVisibility(View.VISIBLE);

        Menu menu = binding.bottomNavigation.getMenu();
        menu.findItem(R.id.ReportPage).setVisible(true);
        menu.findItem(R.id.walletPage).setVisible(false);
        menu.findItem(R.id.ticketPage).setVisible(false);
    }

    private void showUserUI() {
        addDiscount.setVisibility(View.GONE);
        addService.setVisibility(View.GONE);
        addCity.setVisibility(View.GONE);

        serviceHeader.setVisibility(View.GONE);
        cityHeader.setVisibility(View.GONE);
        serviceView.setVisibility(View.GONE);
        cityView.setVisibility(View.GONE);

        Menu menu = binding.bottomNavigation.getMenu();
        menu.findItem(R.id.ReportPage).setVisible(false);
        menu.findItem(R.id.walletPage).setVisible(true);
        menu.findItem(R.id.ticketPage).setVisible(true);
    }

    void checkTypeUser() {
        FirebaseRequest.database.collection("Users")
                .document(FirebaseRequest.mAuth.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    Users user = doc.toObject(Users.class);
                    if (user == null) return;

                    if ("admin".equals(user.getAccountType())) {
                        showAdminUI();
                        GetServices();
                        GetCities();
                    } else {
                        showUserUI();
                    }
                });
    }

    // ===================== GIỮ NGUYÊN CÁC HÀM CŨ =====================

    void GetDiscounts() { /* GIỮ NGUYÊN CODE CỦA BẠN */ }

    void GetServices() { /* GIỮ NGUYÊN CODE CỦA BẠN */ }

    void GetCities() { /* GIỮ NGUYÊN CODE CỦA BẠN */ }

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
}
