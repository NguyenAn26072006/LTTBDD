
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FavoritesActivity extends AppCompatActivity {

    private LinearLayout listFavorites;
    private LinearLayout layoutEmptyFavorites;

    private TextView tvFavoriteTitle;
    private TextView tvFavoriteSummary;
    private TextView tvFilterAll;
    private TextView tvFilterAvailable;
    private TextView tvFilterSold;

    private List<Product> favorites = new ArrayList<>();

    private int userId;
    private String currentFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        listFavorites = findViewById(R.id.listFavorites);
        layoutEmptyFavorites = findViewById(R.id.layoutEmptyFavorites);

        tvFavoriteTitle = findViewById(R.id.tvFavoriteTitle);
        tvFavoriteSummary = findViewById(R.id.tvFavoriteSummary);

        tvFilterAll = findViewById(R.id.tvFilterAll);
        tvFilterAvailable = findViewById(R.id.tvFilterAvailable);
        tvFilterSold = findViewById(R.id.tvFilterSold);

        userId = getSharedPreferences("StudentMarket", MODE_PRIVATE)
                .getInt("userId", 3);

        tvFilterAll.setOnClickListener(v -> selectFilter("ALL"));
        tvFilterAvailable.setOnClickListener(v -> selectFilter("AVAILABLE"));
        tvFilterSold.setOnClickListener(v -> selectFilter("SOLD"));

        Button btnExploreMarket = findViewById(R.id.btnExploreMarket);

        btnExploreMarket.setOnClickListener(v ->
                startActivity(new Intent(this, MainActivity.class)));

        setupBottomNavigation();
        loadFavorites();
    }

    private void loadFavorites() {

        RetrofitClient.getApiService().getFavorites(userId)
                .enqueue(new Callback<List<Product>>() {

                    @Override
                    public void onResponse(
                            Call<List<Product>> call,
                            Response<List<Product>> response) {

                        if (response.isSuccessful() && response.body() != null) {

                            favorites.clear();
                            favorites.addAll(response.body());

                            updateCounts();
                            updateFilterStyle();
                            displayFavorites();

                        } else {
                            Toast.makeText(FavoritesActivity.this,
                                    "Không tải được danh sách yêu thích",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Product>> call, Throwable t) {

                        Toast.makeText(FavoritesActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void updateCounts() {

        int available = 0;
        int sold = 0;

        for (Product product : favorites) {
            if ("AVAILABLE".equalsIgnoreCase(product.status)) {
                available++;
            } else if ("SOLD".equalsIgnoreCase(product.status)) {
                sold++;
            }
        }

        tvFavoriteTitle.setText(
                "Sản phẩm yêu thích " + favorites.size());

        tvFavoriteSummary.setText(
                "Tổng cộng " + favorites.size()
                        + " sản phẩm đang theo dõi");

        tvFilterAll.setText("Tất cả (" + favorites.size() + ")");
        tvFilterAvailable.setText("Còn hàng (" + available + ")");
        tvFilterSold.setText("Đã bán (" + sold + ")");
    }

    private void selectFilter(String filter) {
        currentFilter = filter;
        updateFilterStyle();
        displayFavorites();
    }

    private void updateFilterStyle() {

        tvFilterAll.setBackgroundResource(
                currentFilter.equals("ALL")
                        ? R.drawable.bg_sm_primary_button
                        : R.drawable.bg_sm_chip);

        tvFilterAvailable.setBackgroundResource(
                currentFilter.equals("AVAILABLE")
                        ? R.drawable.bg_sm_primary_button
                        : R.drawable.bg_sm_chip);

        tvFilterSold.setBackgroundResource(
                currentFilter.equals("SOLD")
                        ? R.drawable.bg_sm_primary_button
                        : R.drawable.bg_sm_chip);

        tvFilterAll.setTextColor(getColor(
                currentFilter.equals("ALL")
                        ? android.R.color.white : R.color.sm_text));

        tvFilterAvailable.setTextColor(getColor(
                currentFilter.equals("AVAILABLE")
                        ? android.R.color.white : R.color.sm_text));

        tvFilterSold.setTextColor(getColor(
                currentFilter.equals("SOLD")
                        ? android.R.color.white : R.color.sm_text));
    }

    private void displayFavorites() {

        listFavorites.removeAllViews();

        int displayed = 0;

        for (Product product : favorites) {

            String status = product.status == null
                    ? "" : product.status;

            if (!currentFilter.equals("ALL")
                    && !currentFilter.equalsIgnoreCase(status)) {
                continue;
            }

            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_favorite_product,
                            listFavorites, false);

            ImageView img = item.findViewById(R.id.imgFavoriteProduct);
            TextView name = item.findViewById(R.id.tvFavoriteName);
            TextView price = item.findViewById(R.id.tvFavoritePrice);
            TextView seller = item.findViewById(R.id.tvFavoriteSeller);
            TextView time = item.findViewById(R.id.tvFavoriteTime);
            TextView buy = item.findViewById(R.id.btnFavoriteBuy);
            TextView remove = item.findViewById(R.id.btnRemoveFavorite);

            name.setText(product.name);

            DecimalFormat formatter = new DecimalFormat("#,###");
            price.setText(formatter.format(product.price) + "₫");

            if ("AVAILABLE".equalsIgnoreCase(status)) {
                price.append(" • Còn hàng");
            } else if ("SOLD".equalsIgnoreCase(status)) {
                price.append(" • Đã bán");
            } else {
                price.append(" • " + status);
            }

            // Hiển thị người bán từ API
            seller.setText(product.sellerName == null
                    ? "Người bán"
                    : "🎓 " + product.sellerName);

            if (product.sellerUniversity != null
                    && !product.sellerUniversity.isEmpty()) {
                seller.append(" • " + product.sellerUniversity);
            }

            time.setText(product.favoriteCreatedAt == null
                    ? "Mã sản phẩm: " + product.id
                    : "Đã yêu thích: " + product.favoriteCreatedAt);

            // Ảnh sản phẩm
            if (product.imageUrl != null
                    && !product.imageUrl.isEmpty()) {

                String imageUrl = "http://10.0.2.2:8080"
                        + product.imageUrl;

                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_gallery)
                        .centerCrop()
                        .into(img);
            } else {
                img.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            // Mở chi tiết sản phẩm
            item.setOnClickListener(v -> openProduct(product.id));

            // Mua ngay
            if ("AVAILABLE".equalsIgnoreCase(status)) {
                buy.setText("Mua ngay →");
                buy.setOnClickListener(v -> openProduct(product.id));
            } else {
                buy.setText("Đã bán");
                buy.setAlpha(0.6f);
                buy.setOnClickListener(v ->
                        Toast.makeText(this,
                                "Sản phẩm này đã được bán",
                                Toast.LENGTH_SHORT).show());
            }

            // Xóa yêu thích
            remove.setOnClickListener(v -> removeFavorite(product.id));

            listFavorites.addView(item);
            displayed++;
        }

        layoutEmptyFavorites.setVisibility(
                displayed == 0 ? View.VISIBLE : View.GONE);
    }

    private void openProduct(int productId) {

        Intent intent = new Intent(
                FavoritesActivity.this,
                ProductDetailActivity.class);

        intent.putExtra("product_id", productId);
        startActivity(intent);
    }

    private void removeFavorite(int productId) {

        RetrofitClient.getApiService()
                .removeFavorite(userId, productId)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()) {

                            Toast.makeText(FavoritesActivity.this,
                                    "Đã xóa khỏi yêu thích",
                                    Toast.LENGTH_SHORT).show();

                            loadFavorites();

                        } else {
                            Toast.makeText(FavoritesActivity.this,
                                    "Không thể xóa sản phẩm",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        Toast.makeText(FavoritesActivity.this,
                                "Lỗi kết nối",
                                Toast.LENGTH_SHORT).show();
                    }
                });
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

        navFavorites.setOnClickListener(v -> { });

        navAccount.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listFavorites != null) {
            loadFavorites();
        }
    }
}
