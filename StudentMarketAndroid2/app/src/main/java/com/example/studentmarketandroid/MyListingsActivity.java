
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import adapter.MyListingsAdapter;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MyListingsActivity extends AppCompatActivity {

    private RecyclerView rvMyListings;
    private TextView tvListingCount;

    private Button btnFilterAll;
    private Button btnFilterAvailable;
    private Button btnFilterSold;
    private Button btnFilterHidden;
    private Button btnAddListing;

    private MyListingsAdapter adapter;

    private final List<Product> allProducts = new ArrayList<>();
    private final List<Product> filteredProducts = new ArrayList<>();

    private int sellerId;
    private String currentFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_listings);

        // Nút quay lại
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // Tiêu đề trang
        TextView tvScreenTitle = findViewById(R.id.tvScreenTitle);
        tvScreenTitle.setText("Sản phẩm đã đăng bán");

        SharedPreferences preferences =
                getSharedPreferences("StudentMarket", MODE_PRIVATE);

        sellerId = preferences.getInt("userId", -1);

        if (sellerId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy tài khoản đăng nhập",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        initViews();
        setupRecyclerView();
        setupFilterButtons();

        btnAddListing.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MyListingsActivity.this,
                    SellProductActivity.class
            );
            startActivity(intent);
        });
    }

    private void initViews() {
        rvMyListings = findViewById(R.id.rvMyListings);
        tvListingCount = findViewById(R.id.tvListingCount);

        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterAvailable = findViewById(R.id.btnFilterAvailable);
        btnFilterSold = findViewById(R.id.btnFilterSold);
        btnFilterHidden = findViewById(R.id.btnFilterHidden);

        btnAddListing = findViewById(R.id.btnAddListing);
    }

    private void setupRecyclerView() {
        rvMyListings.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new MyListingsAdapter(
                filteredProducts,
                this::openEditScreen,
                this::deleteProduct
        );

        rvMyListings.setAdapter(adapter);
    }

    private void setupFilterButtons() {
        btnFilterAll.setOnClickListener(v -> {
            currentFilter = "ALL";
            filterProducts();
        });

        btnFilterAvailable.setOnClickListener(v -> {
            currentFilter = "AVAILABLE";
            filterProducts();
        });

        btnFilterSold.setOnClickListener(v -> {
            currentFilter = "SOLD";
            filterProducts();
        });

        btnFilterHidden.setOnClickListener(v -> {
            currentFilter = "HIDDEN";
            filterProducts();
        });
    }

    // Tải danh sách sản phẩm của người bán
    private void loadMyListings() {
        RetrofitClient.getApiService()
                .getSellerProducts(sellerId)
                .enqueue(new Callback<List<Product>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Product>> call,
                            @NonNull Response<List<Product>> response
                    ) {
                        if (response.isSuccessful()
                                && response.body() != null) {

                            allProducts.clear();
                            allProducts.addAll(response.body());

                            updateFilterCounts();
                            filterProducts();

                        } else {
                            Toast.makeText(
                                    MyListingsActivity.this,
                                    "Không tải được danh sách sản phẩm. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Product>> call,
                            @NonNull Throwable t
                    ) {
                        Toast.makeText(
                                MyListingsActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Tải danh sách đơn hàng của người bán
    private void loadSellerOrders() {
        RetrofitClient.getApiService()
                .getSellerOrders(sellerId)
                .enqueue(new Callback<List<Order>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Order>> call,
                            @NonNull Response<List<Order>> response
                    ) {
                        if (response.isSuccessful()
                                && response.body() != null) {

                            adapter.setOrders(response.body());

                        } else {
                            Toast.makeText(
                                    MyListingsActivity.this,
                                    "Không tải được đơn hàng. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Order>> call,
                            @NonNull Throwable t
                    ) {
                        Toast.makeText(
                                MyListingsActivity.this,
                                "Lỗi tải đơn hàng: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void updateFilterCounts() {
        int available = 0;
        int sold = 0;
        int hidden = 0;

        for (Product product : allProducts) {
            if (product.status == null) continue;

            switch (product.status.toUpperCase()) {
                case "AVAILABLE":
                    available++;
                    break;

                case "SOLD":
                    sold++;
                    break;

                case "HIDDEN":
                    hidden++;
                    break;
            }
        }

        btnFilterAll.setText("Tất cả (" + allProducts.size() + ")");
        btnFilterAvailable.setText("Đang bán (" + available + ")");
        btnFilterSold.setText("Đã bán (" + sold + ")");
        btnFilterHidden.setText("Tạm ẩn (" + hidden + ")");

        tvListingCount.setText(allProducts.size() + " tin");
    }

    private void filterProducts() {
        filteredProducts.clear();

        for (Product product : allProducts) {
            if (currentFilter.equals("ALL")) {
                filteredProducts.add(product);

            } else if (product.status != null
                    && product.status.equalsIgnoreCase(currentFilter)) {
                filteredProducts.add(product);
            }
        }

        adapter.notifyDataSetChanged();

        updateFilterButtonStyles();
    }

    private void updateFilterButtonStyles() {
        btnFilterAll.setBackgroundResource(
                currentFilter.equals("ALL")
                        ? R.drawable.bg_sm_chip_blue
                        : R.drawable.bg_sm_chip
        );

        btnFilterAvailable.setBackgroundResource(
                currentFilter.equals("AVAILABLE")
                        ? R.drawable.bg_sm_chip_blue
                        : R.drawable.bg_sm_chip
        );

        btnFilterSold.setBackgroundResource(
                currentFilter.equals("SOLD")
                        ? R.drawable.bg_sm_chip_blue
                        : R.drawable.bg_sm_chip
        );

        btnFilterHidden.setBackgroundResource(
                currentFilter.equals("HIDDEN")
                        ? R.drawable.bg_sm_chip_blue
                        : R.drawable.bg_sm_chip
        );
    }

    private void openEditScreen(Product product) {
        Intent intent = new Intent();

        intent.setClassName(
                this,
                "com.example.studentmarketandroid.EditProductActivity"
        );

        intent.putExtra("productId", product.id);
        startActivity(intent);
    }

    private void deleteProduct(Product product) {
        RetrofitClient.getApiService()
                .deleteProduct(product.id, sellerId)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<Map<String, Object>> call,
                            @NonNull Response<Map<String, Object>> response
                    ) {
                        if (response.isSuccessful()) {
                            Toast.makeText(
                                    MyListingsActivity.this,
                                    "Đã xóa sản phẩm",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadMyListings();

                        } else {
                            String message = "Không thể xóa sản phẩm";

                            if (response.code() == 400) {
                                message = "Sản phẩm đã có đơn hàng hoặc không thể xóa";
                            } else if (response.code() == 403) {
                                message = "Bạn không có quyền xóa sản phẩm này";
                            } else if (response.code() == 404) {
                                message = "Không tìm thấy sản phẩm";
                            }

                            Toast.makeText(
                                    MyListingsActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<Map<String, Object>> call,
                            @NonNull Throwable t
                    ) {
                        Toast.makeText(
                                MyListingsActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (rvMyListings != null && sellerId != -1) {
            loadMyListings();
            loadSellerOrders();
        }
    }
}
