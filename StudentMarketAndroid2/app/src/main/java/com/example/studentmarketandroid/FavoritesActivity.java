
package com.example.studentmarketandroid;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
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
        // Mở đăng bán
        TextView navSell = findViewById(R.id.navSell);

        navSell.setOnClickListener(v -> {
            Intent intent = new Intent(
                    FavoritesActivity.this,
                    SellProductActivity.class
            );
            startActivity(intent);
        });
        userId = getSharedPreferences(
                "StudentMarket",
                MODE_PRIVATE
        ).getInt("userId", -1);

        tvFilterAll.setOnClickListener(v -> selectFilter("ALL"));
        tvFilterAvailable.setOnClickListener(v -> selectFilter("AVAILABLE"));
        tvFilterSold.setOnClickListener(v -> selectFilter("SOLD"));

        Button btnExploreMarket = findViewById(R.id.btnExploreMarket);

        btnExploreMarket.setOnClickListener(v ->
                startActivity(new Intent(this, MainActivity.class)));

        setupBottomNavigation();
        updateFilterStyle();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFavorites();
    }

    // Tải danh sách yêu thích
    private void loadFavorites() {

        if (userId == -1) {
            favorites.clear();
            updateCounts();
            displayFavorites();
            return;
        }

        RetrofitClient.getApiService().getFavorites(userId)
                .enqueue(new Callback<List<Product>>() {

                    @Override
                    public void onResponse(
                            Call<List<Product>> call,
                            Response<List<Product>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            favorites.clear();
                            favorites.addAll(response.body());

                            updateCounts();
                            updateFilterStyle();
                            displayFavorites();

                        } else {
                            Toast.makeText(
                                    FavoritesActivity.this,
                                    "Không tải được danh sách yêu thích",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Product>> call,
                            Throwable t) {

                        Toast.makeText(
                                FavoritesActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Cập nhật số lượng sản phẩm
    private void updateCounts() {

        int available = 0;
        int sold = 0;
        int reserved = 0;

        for (Product product : favorites) {

            if ("AVAILABLE".equalsIgnoreCase(product.status)) {
                available++;
            } else if ("SOLD".equalsIgnoreCase(product.status)) {
                sold++;
            } else if ("RESERVED".equalsIgnoreCase(product.status)) {
                reserved++;
            }
        }

        tvFavoriteTitle.setText(
                "Sản phẩm yêu thích (" + favorites.size() + ")"
        );

        tvFavoriteSummary.setText(
                available + " còn hàng • "
                        + reserved + " đang giữ • "
                        + sold + " đã bán"
        );

        tvFilterAll.setText("Tất cả (" + favorites.size() + ")");
        tvFilterAvailable.setText("Còn hàng (" + available + ")");
        tvFilterSold.setText("Đã bán (" + sold + ")");
    }

    private void selectFilter(String filter) {
        currentFilter = filter;
        updateFilterStyle();
        displayFavorites();
    }

    // Định dạng bộ lọc
    private void updateFilterStyle() {

        tvFilterAll.setBackgroundResource(
                currentFilter.equals("ALL")
                        ? R.drawable.bg_sm_primary_button
                        : R.drawable.bg_sm_chip
        );

        tvFilterAvailable.setBackgroundResource(
                currentFilter.equals("AVAILABLE")
                        ? R.drawable.bg_sm_primary_button
                        : R.drawable.bg_sm_chip
        );

        tvFilterSold.setBackgroundResource(
                currentFilter.equals("SOLD")
                        ? R.drawable.bg_sm_primary_button
                        : R.drawable.bg_sm_chip
        );

        tvFilterAll.setTextColor(Color.parseColor(
                currentFilter.equals("ALL") ? "#FFFFFF" : "#333333"
        ));

        tvFilterAvailable.setTextColor(Color.parseColor(
                currentFilter.equals("AVAILABLE") ? "#FFFFFF" : "#333333"
        ));

        tvFilterSold.setTextColor(Color.parseColor(
                currentFilter.equals("SOLD") ? "#FFFFFF" : "#333333"
        ));
    }

    // Hiển thị danh sách sản phẩm
    private void displayFavorites() {

        listFavorites.removeAllViews();

        int displayed = 0;

        for (Product product : favorites) {

            String status = product.status == null
                    ? "" : product.status.trim();

            if (!currentFilter.equals("ALL")
                    && !currentFilter.equalsIgnoreCase(status)) {
                continue;
            }

            View item = LayoutInflater.from(this)
                    .inflate(
                            R.layout.item_favorite_product,
                            listFavorites,
                            false
                    );

            ImageView img = item.findViewById(R.id.imgFavoriteProduct);

            TextView name = item.findViewById(R.id.tvFavoriteName);
            TextView price = item.findViewById(R.id.tvFavoritePrice);
            TextView statusView = item.findViewById(R.id.tvFavoriteStatus);
            TextView seller = item.findViewById(R.id.tvFavoriteSeller);
            TextView time = item.findViewById(R.id.tvFavoriteTime);

            TextView buy = item.findViewById(R.id.btnFavoriteBuy);
            TextView remove = item.findViewById(R.id.btnRemoveFavorite);

            // Tên sản phẩm
            name.setText(
                    product.name == null ? "Sản phẩm" : product.name
            );

            // Giá sản phẩm
            DecimalFormat formatter = new DecimalFormat("#,###");
            price.setText(formatter.format(product.price) + "₫");

            // Tình trạng sản phẩm
            displayStatus(statusView, status);

            // Người bán
            seller.setText(
                    product.sellerName == null
                            ? "Người bán"
                            : "🎓 " + product.sellerName
            );

            if (product.sellerUniversity != null
                    && !product.sellerUniversity.isEmpty()) {

                seller.append(" • " + product.sellerUniversity);
            }

            // Thời gian yêu thích
            time.setText(
                    product.favoriteCreatedAt == null
                            ? "Mã sản phẩm: " + product.id
                            : "Đã yêu thích: " + product.favoriteCreatedAt
            );

            // Tải ảnh sản phẩm
            loadProductImage(img, product.imageUrl);

            // Mở chi tiết sản phẩm
            item.setOnClickListener(v -> openProduct(product.id));

            // Nút mua ngay
            if ("AVAILABLE".equalsIgnoreCase(status)) {

                buy.setText("Mua ngay →");
                buy.setEnabled(true);
                buy.setAlpha(1f);

                buy.setOnClickListener(v -> openProduct(product.id));

            } else {

                buy.setText("Không khả dụng");
                buy.setEnabled(false);
                buy.setAlpha(0.5f);
            }

            // Xóa yêu thích
            remove.setOnClickListener(v -> removeFavorite(product.id));

            listFavorites.addView(item);
            displayed++;
        }

        layoutEmptyFavorites.setVisibility(
                displayed == 0 ? View.VISIBLE : View.GONE
        );
    }

    // Hiển thị trạng thái
    private void displayStatus(TextView view, String status) {

        if ("AVAILABLE".equalsIgnoreCase(status)) {

            view.setText("● Còn hàng");
            view.setTextColor(Color.parseColor("#16A34A"));

        } else if ("RESERVED".equalsIgnoreCase(status)) {

            view.setText("● Đang giữ");
            view.setTextColor(Color.parseColor("#D97706"));

        } else if ("SOLD".equalsIgnoreCase(status)) {

            view.setText("● Đã bán");
            view.setTextColor(Color.parseColor("#DC2626"));

        } else if ("HIDDEN".equalsIgnoreCase(status)) {

            view.setText("● Đã ẩn");
            view.setTextColor(Color.parseColor("#777777"));

        } else {

            view.setText("● Không xác định");
            view.setTextColor(Color.GRAY);
        }
    }

    // Ghép đường dẫn ảnh với URL API
    private String buildImageUrl(String imageUrl) {

        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            return null;
        }

        imageUrl = imageUrl.trim();

        String baseUrl = RetrofitClient.getBaseUrl();

        // Nếu ảnh đã có URL đầy đủ
        if (imageUrl.startsWith("http://")
                || imageUrl.startsWith("https://")) {

            Uri imageUri = Uri.parse(imageUrl);
            String host = imageUri.getHost();

            // Chuyển URL localhost cũ sang Cloudflare
            if ("localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equalsIgnoreCase(host)
                    || "10.0.2.2".equalsIgnoreCase(host)
                    || (host != null && host.endsWith(".trycloudflare.com"))) {

                String path = imageUri.getEncodedPath();

                String result = baseUrl
                        + (path == null ? "" :
                        (path.startsWith("/") ? path.substring(1) : path));

                if (imageUri.getEncodedQuery() != null) {
                    result += "?" + imageUri.getEncodedQuery();
                }

                return result;
            }

            return imageUrl;
        }

        // Nếu ảnh chỉ có đường dẫn tương đối
        if (imageUrl.startsWith("/")) {
            imageUrl = imageUrl.substring(1);
        }

        return baseUrl + imageUrl;
    }

    // Tải ảnh bằng Glide
    private void loadProductImage(ImageView imageView, String imageUrl) {

        String url = buildImageUrl(imageUrl);

        if (url == null) {
            imageView.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );
            return;
        }

        Glide.with(this)
                .load(url)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(imageView);
    }

    // Mở chi tiết sản phẩm
    private void openProduct(int productId) {

        Intent intent = new Intent(
                FavoritesActivity.this,
                ProductDetailActivity.class
        );

        intent.putExtra("product_id", productId);
        startActivity(intent);
    }

    // Xóa sản phẩm khỏi yêu thích
    private void removeFavorite(int productId) {

        RetrofitClient.getApiService()
                .removeFavorite(userId, productId)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()) {

                            Toast.makeText(
                                    FavoritesActivity.this,
                                    "Đã xóa khỏi yêu thích",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadFavorites();

                        } else {

                            Toast.makeText(
                                    FavoritesActivity.this,
                                    "Không thể xóa sản phẩm",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        Toast.makeText(
                                FavoritesActivity.this,
                                "Lỗi kết nối",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // Thanh điều hướng dưới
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
}
