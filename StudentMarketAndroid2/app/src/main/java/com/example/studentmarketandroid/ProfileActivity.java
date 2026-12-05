
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Profile;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfilePhone;
    private TextView tvProfileUniversity;
    private TextView tvProfileAddress;

    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvProfilePhone = findViewById(R.id.tvProfilePhone);
        tvProfileUniversity = findViewById(R.id.tvProfileUniversity);
        tvProfileAddress = findViewById(R.id.tvProfileAddress);
        // Mở đăng bán
        TextView navSell = findViewById(R.id.navSell);

        navSell.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ProfileActivity.this,
                    SellProductActivity.class
            );
            startActivity(intent);
        });
        userId = getSharedPreferences("StudentMarket", MODE_PRIVATE)
                .getInt("userId", 3);

        setupButtons();
        setupBottomNavigation();
        loadProfile();
    }

    private void loadProfile() {

        RetrofitClient.getApiService()
                .getProfile(userId)
                .enqueue(new Callback<Profile>() {

                    @Override
                    public void onResponse(
                            Call<Profile> call,
                            Response<Profile> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Profile profile = response.body();

                            tvProfileName.setText(
                                    getValue(profile.fullName, "Chưa cập nhật tên"));

                            tvProfileEmail.setText(
                                    getValue(profile.email, "Chưa cập nhật email"));

                            tvProfilePhone.setText(
                                    "SĐT: " + getValue(profile.phone, "Chưa cập nhật"));

                            tvProfileUniversity.setText(
                                    "● " + getValue(
                                            profile.university,
                                            "Chưa cập nhật trường"));

                            String address = "⌖ Địa chỉ nhận hàng\n";

                            if (profile.recipientName != null) {
                                address += profile.recipientName + "\n";
                            }

                            if (profile.addressPhone != null) {
                                address += profile.addressPhone + "\n";
                            }

                            if (profile.addressDetail != null) {
                                address += profile.addressDetail;
                            }

                            if (profile.addressDetail == null
                                    && profile.recipientName == null) {
                                address += "Chưa có địa chỉ nhận hàng";
                            }

                            tvProfileAddress.setText(address);

                        } else {
                            Toast.makeText(ProfileActivity.this,
                                    "Không tìm thấy thông tin tài khoản",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Profile> call, Throwable t) {

                        Toast.makeText(ProfileActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private String getValue(String value, String defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value;
    }

    private void setupButtons() {

        Button btnEditProfile = findViewById(R.id.btnEditProfile);

        btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(this, EditProfileActivity.class)));
        // Đơn hàng của tôi
        findViewById(R.id.btnMyOrders).setOnClickListener(v ->
                startActivity(new Intent(this, MyOrdersActivity.class)));

        // Sản phẩm yêu thích
        findViewById(R.id.btnWishlist).setOnClickListener(v ->
                startActivity(new Intent(this, FavoritesActivity.class)));

        // Cài đặt ứng dụng
        findViewById(R.id.btnAppSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
// Sản phẩm đã đăng bán
        findViewById(R.id.btnMyListings).setOnClickListener(v ->
                startActivity(new Intent(this, MyListingsActivity.class)));
        // Đăng xuất
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
    }

    private void setupBottomNavigation() {

        TextView navHome = findViewById(R.id.navHome);
        TextView navCategories = findViewById(R.id.navCategories);
        TextView navFavorites = findViewById(R.id.navFavorites);
        TextView navAccount = findViewById(R.id.navAccount);

        navHome.setOnClickListener(v ->
                startActivity(new Intent(this, MainActivity.class)));

        navCategories.setOnClickListener(v ->
                startActivity(new Intent(this, CategoriesActivity.class)));

        navFavorites.setOnClickListener(v ->
                startActivity(new Intent(this, FavoritesActivity.class)));

        navAccount.setOnClickListener(v -> { });
    }

    private void logout() {

        getSharedPreferences("StudentMarket", MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvProfileName != null) {
            loadProfile();
        }
    }
}
