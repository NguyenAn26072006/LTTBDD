
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.TextView;
import android.content.Intent;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import adapter.ProductAdapter;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;
import com.example.studentmarketandroid.model.Profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerProducts;
    private RecyclerView recyclerFeatured;

    private ProductAdapter productAdapter;
    private ProductAdapter featuredAdapter;

    private List<Product> productList;
    private List<Product> featuredList;

    // Thông tin người dùng trên trang chủ
    private TextView tvHomeGreeting;
    private TextView tvHomeUniversity;

    // Số thông báo chưa đọc
    private TextView tvNotificationBadge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);

        EditText edtSearch = findViewById(R.id.edtSearch);
        TextView btnHomeChat = findViewById(R.id.btnHomeChat);

        // Thông tin người dùng
        tvHomeGreeting = findViewById(R.id.tvHomeGreeting);
        tvHomeUniversity = findViewById(R.id.tvHomeUniversity);

        // Hiển thị số thông báo chưa đọc
        tvNotificationBadge = findViewById(R.id.tvNotificationBadge);

        // Mở danh sách tin nhắn
        btnHomeChat.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    ChatListActivity.class
            );
            startActivity(intent);
        });

        // Mở tìm kiếm
        edtSearch.setFocusable(false);
        edtSearch.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    SearchActivity.class
            );
            startActivity(intent);
        });

        // Mở đăng bán
        TextView navSell = findViewById(R.id.navSell);

        navSell.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    SellProductActivity.class
            );
            startActivity(intent);
        });

        // Mở thông báo
        TextView btnHomeNotification =
                findViewById(R.id.btnHomeNotification);

        btnHomeNotification.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    NotificationsActivity.class
            );
            startActivity(intent);
        });

        // Thanh điều hướng dưới
        TextView navHome = findViewById(R.id.navHome);
        TextView navCategories = findViewById(R.id.navCategories);
        TextView navFavorites = findViewById(R.id.navFavorites);
        TextView navAccount = findViewById(R.id.navAccount);

        navHome.setOnClickListener(v -> {
            // Đang ở trang Home
        });

        navCategories.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    CategoriesActivity.class
            ));
        });

        navFavorites.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    FavoritesActivity.class
            ));
        });

        navAccount.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    ProfileActivity.class
            ));
        });

        // Danh mục chính
        TextView tvHomeBook = findViewById(R.id.tvHomeBook);
        TextView tvHomeLaptop = findViewById(R.id.tvHomeLaptop);
        TextView tvHomePhone = findViewById(R.id.tvHomePhone);
        TextView tvHomeStudy = findViewById(R.id.tvHomeStudy);

        View.OnClickListener openCategories = v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    CategoriesActivity.class
            );
            startActivity(intent);
        };

        tvHomeBook.setOnClickListener(openCategories);
        tvHomeLaptop.setOnClickListener(openCategories);
        tvHomePhone.setOnClickListener(openCategories);
        tvHomeStudy.setOnClickListener(openCategories);

        // RecyclerView sản phẩm
        recyclerProducts = findViewById(R.id.recyclerProducts);
        recyclerFeatured = findViewById(R.id.recyclerFeatured);

        productList = new ArrayList<>();
        featuredList = new ArrayList<>();

        recyclerProducts.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerFeatured.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        productAdapter = new ProductAdapter(productList);
        featuredAdapter = new ProductAdapter(featuredList);

        recyclerProducts.setAdapter(productAdapter);
        recyclerFeatured.setAdapter(featuredAdapter);

        loadProducts();
    }

    // Tự cập nhật dữ liệu khi quay lại Home
    @Override
    protected void onResume() {
        super.onResume();

        loadUserProfile();

        if (tvNotificationBadge != null) {
            loadUnreadNotificationCount();
        }
    }

    // Lấy thông tin người dùng từ API
    private void loadUserProfile() {

        int userId = getSharedPreferences(
                "StudentMarket",
                MODE_PRIVATE
        ).getInt("userId", -1);

        if (userId == -1) {
            tvHomeGreeting.setText("Xin chào 👋");
            tvHomeUniversity.setText("🎓 Chưa cập nhật trường");
            return;
        }

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getProfile(userId).enqueue(
                new Callback<Profile>() {

                    @Override
                    public void onResponse(
                            Call<Profile> call,
                            Response<Profile> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Profile profile = response.body();

                            String name = profile.fullName;
                            String university = profile.university;

                            // Hiển thị tên người dùng
                            if (name != null && !name.trim().isEmpty()) {
                                tvHomeGreeting.setText(
                                        "Xin chào, " + name + " 👋"
                                );
                            } else {
                                tvHomeGreeting.setText("Xin chào 👋");
                            }

                            // Hiển thị trường học
                            if (university != null
                                    && !university.trim().isEmpty()) {

                                tvHomeUniversity.setText(
                                        "🎓 " + university
                                );

                            } else {
                                tvHomeUniversity.setText(
                                        "🎓 Chưa cập nhật trường"
                                );
                            }

                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Profile> call,
                            Throwable t) {

                        tvHomeGreeting.setText("Xin chào 👋");
                        tvHomeUniversity.setText(
                                "🎓 Chưa cập nhật trường"
                        );
                    }
                }
        );
    }

    // Lấy số lượng thông báo chưa đọc từ API
    private void loadUnreadNotificationCount() {

        int userId = getSharedPreferences(
                "StudentMarket",
                MODE_PRIVATE
        ).getInt("userId", -1);

        if (userId == -1) {
            tvNotificationBadge.setVisibility(View.GONE);
            return;
        }

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getUnreadNotificationCount(userId).enqueue(
                new Callback<Map<String, Integer>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Integer>> call,
                            Response<Map<String, Integer>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Integer count = response.body().get("unreadCount");

                            if (count != null && count > 0) {

                                tvNotificationBadge.setText(
                                        count > 99
                                                ? "99+"
                                                : String.valueOf(count)
                                );

                                tvNotificationBadge.setVisibility(
                                        View.VISIBLE
                                );

                            } else {
                                tvNotificationBadge.setVisibility(
                                        View.GONE
                                );
                            }
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Integer>> call,
                            Throwable t) {

                        tvNotificationBadge.setVisibility(View.GONE);
                    }
                }
        );
    }

    // Lấy danh sách sản phẩm
    private void loadProducts() {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getProducts().enqueue(new Callback<List<Product>>() {

            @Override
            public void onResponse(
                    Call<List<Product>> call,
                    Response<List<Product>> response) {

                if (response.isSuccessful() && response.body() != null) {

                    productList.clear();
                    productList.addAll(response.body());

                    productAdapter.notifyDataSetChanged();

                    featuredList.clear();

                    int count = Math.min(4, productList.size());

                    for (int i = 0; i < count; i++) {
                        featuredList.add(productList.get(i));
                    }

                    featuredAdapter.notifyDataSetChanged();

                } else {
                    Toast.makeText(
                            MainActivity.this,
                            "Không lấy được danh sách sản phẩm",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<List<Product>> call,
                    Throwable t) {

                t.printStackTrace();

                Toast.makeText(
                        MainActivity.this,
                        "Lỗi: " + t.getClass().getSimpleName()
                                + " - " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
