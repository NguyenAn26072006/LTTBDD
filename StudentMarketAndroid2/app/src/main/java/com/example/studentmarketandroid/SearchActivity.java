package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import adapter.ProductAdapter;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Category;
import com.example.studentmarketandroid.model.Product;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchActivity extends AppCompatActivity {

    private static final int REQUEST_FILTER = 100;

    private static final String PREF_NAME = "StudentMarketSearch";
    private static final String KEY_HISTORY = "search_history";
    private static final String KEY_ALERTS = "search_alerts";

    private EditText edtSearch;
    private RecyclerView gridSearchResults;

    private TextView tvSearchResultCount;
    private TextView tvClearHistory;
    private TextView tvSortProducts;
    private TextView btnSearchCategory;
    private TextView btnOpenFilter;
    private TextView btnCreateSearchAlert;

    private LinearLayout layoutSearchHistory;

    private SharedPreferences preferences;

    private ProductAdapter productAdapter;

    // Danh sách sản phẩm gốc từ API
    private final List<Product> allSearchProducts = new ArrayList<>();

    // Danh sách sau khi lọc
    private final List<Product> productList = new ArrayList<>();

    private final List<Category> categoryList = new ArrayList<>();

    private final Handler searchHandler =
            new Handler(Looper.getMainLooper());

    private Runnable searchRunnable;

    private Call<List<Product>> activeCall;

    private int selectedCategoryId = 0;

    // Bộ lọc giá và tình trạng
    private double minPrice = 0;
    private double maxPrice = 100000000;
    private int conditionIndex = 0;

    // 0: phù hợp, 1: giá tăng, 2: giá giảm, 3: tên A-Z
    private int sortOption = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);
        TextView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());
        edtSearch = findViewById(R.id.edtSearch);
        gridSearchResults = findViewById(R.id.gridSearchResults);

        layoutSearchHistory = findViewById(R.id.layoutSearchHistory);
        tvClearHistory = findViewById(R.id.tvClearHistory);
        tvSearchResultCount = findViewById(R.id.tvSearchResultCount);
        tvSortProducts = findViewById(R.id.tvSortProducts);

        btnSearchCategory = findViewById(R.id.btnSearchCategory);
        btnOpenFilter = findViewById(R.id.btnOpenFilter);
        btnCreateSearchAlert = findViewById(R.id.btnCreateSearchAlert);

        preferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        gridSearchResults.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        productAdapter = new ProductAdapter(productList);
        gridSearchResults.setAdapter(productAdapter);

        loadSearchHistory();
        loadSearchCategories();

        btnSearchCategory.setOnClickListener(v -> showCategoryDialog());

        btnOpenFilter.setOnClickListener(v -> {
            Intent intent = new Intent(
                    SearchActivity.this,
                    FilterActivity.class
            );
            startActivityForResult(intent, REQUEST_FILTER);
        });

        tvSortProducts.setOnClickListener(v -> showSortDialog());

        tvClearHistory.setOnClickListener(v -> {
            preferences.edit().remove(KEY_HISTORY).apply();
            loadSearchHistory();

            Toast.makeText(
                    this,
                    "Đã xóa lịch sử tìm kiếm",
                    Toast.LENGTH_SHORT
            ).show();
        });

        btnCreateSearchAlert.setOnClickListener(v -> saveSearchAlert());

        // Nhận từ khóa từ màn hình khác nếu có
        String keyword = getIntent().getStringExtra("keyword");

        if (keyword != null && !keyword.trim().isEmpty()) {
            edtSearch.setText(keyword);
            edtSearch.setSelection(edtSearch.length());
        }

        edtSearch.addTextChangedListener(new android.text.TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                if (activeCall != null) {
                    activeCall.cancel();
                }

                String text = s.toString().trim();

                searchRunnable = () -> loadSearchProducts(text);

                // Chờ người dùng ngừng gõ 500ms rồi mới tìm
                searchHandler.postDelayed(searchRunnable, 500);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });

        // Nếu không có từ khóa và không chọn danh mục thì chưa tải sản phẩm
        if (keyword == null || keyword.trim().isEmpty()) {
            tvSearchResultCount.setText(
                    "Nhập từ khóa hoặc chọn danh mục"
            );
        }
    }

    // =========================
    // TÌM KIẾM VÀ TẢI SẢN PHẨM
    // =========================

    private void loadSearchProducts(String keyword) {

        if (activeCall != null) {
            activeCall.cancel();
        }

        ApiService apiService = RetrofitClient.getApiService();

        if (!keyword.isEmpty()) {
            saveSearchHistory(keyword);

            activeCall = apiService.searchProducts(keyword);

        } else if (selectedCategoryId != 0) {

            activeCall = apiService.getProductsByCategory(
                    selectedCategoryId
            );

        } else {
            allSearchProducts.clear();
            productList.clear();
            productAdapter.notifyDataSetChanged();

            tvSearchResultCount.setText(
                    "Nhập từ khóa hoặc chọn danh mục"
            );
            return;
        }

        activeCall.enqueue(new Callback<List<Product>>() {

            @Override
            public void onResponse(
                    Call<List<Product>> call,
                    Response<List<Product>> response) {

                if (call.isCanceled()) return;

                if (response.isSuccessful() && response.body() != null) {

                    allSearchProducts.clear();
                    allSearchProducts.addAll(response.body());

                    applyProductFilters();

                } else {
                    allSearchProducts.clear();
                    productList.clear();
                    productAdapter.notifyDataSetChanged();

                    tvSearchResultCount.setText(
                            "Không thể tải kết quả tìm kiếm"
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<List<Product>> call,
                    Throwable t) {

                if (call.isCanceled()) return;

                tvSearchResultCount.setText("Lỗi kết nối API");

                Toast.makeText(
                        SearchActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    // =========================
    // LỌC DANH MỤC, GIÁ, TÌNH TRẠNG
    // =========================

    private void applyProductFilters() {

        productList.clear();

        for (Product product : allSearchProducts) {

            // Lọc danh mục
            if (selectedCategoryId != 0
                    && product.categoryId != selectedCategoryId) {
                continue;
            }

            // Lọc giá
            if (product.price < minPrice || product.price > maxPrice) {
                continue;
            }

            // Lọc tình trạng
            if (!matchesCondition(product)) {
                continue;
            }

            productList.add(product);
        }

        sortProducts();

        productAdapter.notifyDataSetChanged();

        tvSearchResultCount.setText(
                "Tìm thấy " + productList.size() + " sản phẩm"
        );

        if (productList.isEmpty()) {
            tvSearchResultCount.setText(
                    "Không tìm thấy sản phẩm phù hợp"
            );
        }
    }

    private boolean matchesCondition(Product product) {

        if (conditionIndex == 0) {
            return true;
        }

        String condition = product.productCondition;

        if (condition == null) {
            condition = "";
        }

        condition = condition.toLowerCase().trim();

        if (conditionIndex == 1) {
            return condition.contains("new")
                    || condition.contains("mới")
                    || condition.contains("100%");
        }

        if (conditionIndex == 2) {
            return condition.contains("90")
                    || condition.contains("like_new")
                    || condition.contains("like new")
                    || condition.contains("như mới")
                    || condition.contains("nhu moi");
        }

        if (conditionIndex == 3) {
            return condition.contains("used")
                    || condition.contains("đã qua sử dụng")
                    || condition.contains("da qua su dung")
                    || condition.contains("cũ")
                    || condition.contains("cu");
        }

        return true;
    }

    // =========================
    // DANH MỤC
    // =========================

    private void loadSearchCategories() {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getCategories().enqueue(
                new Callback<List<Category>>() {

                    @Override
                    public void onResponse(
                            Call<List<Category>> call,
                            Response<List<Category>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            categoryList.clear();
                            categoryList.addAll(response.body());
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Category>> call,
                            Throwable t) {

                        Toast.makeText(
                                SearchActivity.this,
                                "Không tải được danh mục",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void showCategoryDialog() {

        if (categoryList.isEmpty()) {
            Toast.makeText(
                    this,
                    "Danh mục chưa được tải",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        List<String> names = new ArrayList<>();
        names.add("Tất cả danh mục");

        for (Category category : categoryList) {
            names.add(category.name);
        }

        String[] options = names.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("Chọn danh mục")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        selectedCategoryId = 0;
                        btnSearchCategory.setText(
                                "Tất cả danh mục ⌄"
                        );
                    } else {
                        Category category = categoryList.get(which - 1);

                        selectedCategoryId = category.id;

                        btnSearchCategory.setText(
                                category.name + " ⌄"
                        );
                    }

                    String keyword = edtSearch.getText()
                            .toString().trim();

                    loadSearchProducts(keyword);
                })
                .show();
    }

    // =========================
    // BỘ LỌC GIÁ VÀ TÌNH TRẠNG
    // =========================

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            @Nullable Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_FILTER
                && resultCode == RESULT_OK
                && data != null) {

            minPrice = data.getDoubleExtra("minPrice", 0);
            maxPrice = data.getDoubleExtra(
                    "maxPrice",
                    100000000
            );

            conditionIndex = data.getIntExtra(
                    "conditionIndex",
                    0
            );

            if (!allSearchProducts.isEmpty()) {
                applyProductFilters();
            } else {
                loadSearchProducts(
                        edtSearch.getText().toString().trim()
                );
            }
        }
    }

    // =========================
    // SẮP XẾP
    // =========================

    private void showSortDialog() {

        String[] options = {
                "Phù hợp nhất",
                "Giá thấp đến cao",
                "Giá cao đến thấp",
                "Tên sản phẩm A-Z"
        };

        new AlertDialog.Builder(this)
                .setTitle("Sắp xếp sản phẩm")
                .setItems(options, (dialog, which) -> {

                    sortOption = which;

                    if (which == 0) {
                        tvSortProducts.setText(
                                "Phù hợp nhất  ≡"
                        );
                    } else if (which == 1) {
                        tvSortProducts.setText(
                                "Giá thấp đến cao  ≡"
                        );
                    } else if (which == 2) {
                        tvSortProducts.setText(
                                "Giá cao đến thấp  ≡"
                        );
                    } else {
                        tvSortProducts.setText(
                                "Tên sản phẩm A-Z  ≡"
                        );
                    }

                    applyProductFilters();
                })
                .show();
    }

    private void sortProducts() {

        if (sortOption == 1) {

            Collections.sort(
                    productList,
                    Comparator.comparingDouble(p -> p.price)
            );

        } else if (sortOption == 2) {

            Collections.sort(
                    productList,
                    (p1, p2) -> Double.compare(
                            p2.price,
                            p1.price
                    )
            );

        } else if (sortOption == 3) {

            Collections.sort(
                    productList,
                    Comparator.comparing(
                            p -> p.name == null ? "" : p.name,
                            String.CASE_INSENSITIVE_ORDER
                    )
            );
        }
    }

    // =========================
    // LỊCH SỬ TÌM KIẾM
    // =========================

    private void loadSearchHistory() {

        layoutSearchHistory.removeAllViews();

        Set<String> savedHistory = preferences.getStringSet(
                KEY_HISTORY,
                new LinkedHashSet<>()
        );

        LinkedHashSet<String> history =
                new LinkedHashSet<>(savedHistory);

        if (history.isEmpty()) {

            TextView empty = new TextView(this);
            empty.setText("Chưa có lịch sử tìm kiếm");
            empty.setTextColor(Color.GRAY);

            layoutSearchHistory.addView(empty);
            return;
        }

        for (String keyword : history) {

            TextView item = new TextView(this);

            item.setText("◷  " + keyword);
            item.setTextColor(Color.DKGRAY);
            item.setTextSize(13);
            item.setGravity(Gravity.CENTER);
            item.setPadding(14, 10, 14, 10);

            GradientDrawable background =
                    new GradientDrawable();

            background.setColor(Color.WHITE);
            background.setCornerRadius(30);
            background.setStroke(1, Color.LTGRAY);

            item.setBackground(background);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 0, 8, 8);
            item.setLayoutParams(params);

            item.setOnClickListener(v -> {
                edtSearch.setText(keyword);
                edtSearch.setSelection(keyword.length());
            });

            layoutSearchHistory.addView(item);
        }
    }

    private void saveSearchHistory(String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return;
        }

        LinkedHashSet<String> history =
                new LinkedHashSet<>(
                        preferences.getStringSet(
                                KEY_HISTORY,
                                new LinkedHashSet<>()
                        )
                );

        history.remove(keyword);
        history.add(keyword);

        while (history.size() > 10) {
            history.remove(history.iterator().next());
        }

        preferences.edit()
                .putStringSet(KEY_HISTORY, history)
                .apply();

        loadSearchHistory();
    }

    // =========================
    // LƯU TỪ KHÓA THÔNG BÁO
    // =========================

    private void saveSearchAlert() {

        String keyword = edtSearch.getText()
                .toString().trim();

        if (keyword.isEmpty()) {
            Toast.makeText(
                    this,
                    "Hãy nhập từ khóa trước",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        LinkedHashSet<String> alerts =
                new LinkedHashSet<>(
                        preferences.getStringSet(
                                KEY_ALERTS,
                                new LinkedHashSet<>()
                        )
                );

        alerts.add(keyword);

        preferences.edit()
                .putStringSet(KEY_ALERTS, alerts)
                .apply();

        Toast.makeText(
                this,
                "Đã lưu từ khóa tìm kiếm trên thiết bị",
                Toast.LENGTH_LONG
        ).show();
    }

    // =========================
    // DỌN DẸP
    // =========================

    @Override
    protected void onDestroy() {
        super.onDestroy();

        searchHandler.removeCallbacksAndMessages(null);

        if (activeCall != null) {
            activeCall.cancel();
        }
    }
}