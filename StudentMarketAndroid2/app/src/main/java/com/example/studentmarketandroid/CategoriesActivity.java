
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import adapter.ProductAdapter;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Category;
import com.example.studentmarketandroid.model.Product;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CategoriesActivity extends AppCompatActivity {

    private static final int REQUEST_FILTER = 100;

    private LinearLayout layoutCategoryList;
    private EditText edtCategorySearch;
    private TextView tvCategoryTotal;
    private TextView tvSelectedCategory;
    private RecyclerView recyclerCategoryProducts;

    private List<Category> categoryList = new ArrayList<>();
    private List<Product> productList = new ArrayList<>();
    private List<Product> originalProductList = new ArrayList<>();

    private ProductAdapter productAdapter;

    private double minPrice = 0;
    private double maxPrice = 0;
    private int conditionIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);
        TextView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());
        // Mở đăng bán
        TextView navSell = findViewById(R.id.navSell);

        navSell.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CategoriesActivity.this,
                    SellProductActivity.class
            );
            startActivity(intent);
        });
        TextView navHome = findViewById(R.id.navHome);
        TextView navCategories = findViewById(R.id.navCategories);
        TextView navFavorites = findViewById(R.id.navFavorites);
        TextView navAccount = findViewById(R.id.navAccount);

// Trang chủ
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CategoriesActivity.this,
                    MainActivity.class
            );
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });

// Danh mục: đang ở trang này nên không cần chuyển
        navCategories.setOnClickListener(v -> {
        });

// Yêu thích
        navFavorites.setOnClickListener(v -> {
            startActivity(new Intent(
                    CategoriesActivity.this,
                    FavoritesActivity.class
            ));
        });

// Tài khoản
        navAccount.setOnClickListener(v -> {
            startActivity(new Intent(
                    CategoriesActivity.this,
                    ProfileActivity.class
            ));
        });

        layoutCategoryList = findViewById(R.id.layoutCategoryList);
        edtCategorySearch = findViewById(R.id.edtCategorySearch);
        tvCategoryTotal = findViewById(R.id.tvCategoryTotal);
        tvSelectedCategory = findViewById(R.id.tvSelectedCategory);
        recyclerCategoryProducts = findViewById(R.id.recyclerCategoryProducts);

        TextView btnOpenFilter = findViewById(R.id.btnOpenFilter);

        btnOpenFilter.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CategoriesActivity.this,
                    FilterActivity.class
            );

            startActivityForResult(intent, REQUEST_FILTER);
        });

        recyclerCategoryProducts.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        productAdapter = new ProductAdapter(productList);
        recyclerCategoryProducts.setAdapter(productAdapter);

        loadCategories();

        edtCategorySearch.addTextChangedListener(
                new android.text.TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start, int before, int count) {
                        displayCategories(s.toString());
                    }

                    @Override
                    public void afterTextChanged(
                            android.text.Editable s) {
                    }
                }
        );
    }

    private void loadCategories() {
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

                            tvCategoryTotal.setText(
                                    categoryList.size()
                                            + " danh mục sản phẩm"
                            );

                            displayCategories("");

                        } else {
                            Toast.makeText(
                                    CategoriesActivity.this,
                                    "Không lấy được danh mục",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Category>> call,
                            Throwable t) {

                        Toast.makeText(
                                CategoriesActivity.this,
                                "Lỗi tải danh mục: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void displayCategories(String keyword) {
        layoutCategoryList.removeAllViews();

        for (Category category : categoryList) {

            if (category.name == null
                    || !category.name.toLowerCase(Locale.ROOT)
                    .contains(keyword.toLowerCase(Locale.ROOT))) {
                continue;
            }

            View item = LayoutInflater.from(this).inflate(
                    R.layout.item_category,
                    layoutCategoryList,
                    false
            );

            TextView tvIcon =
                    item.findViewById(R.id.tvCategoryIcon);

            TextView tvName =
                    item.findViewById(R.id.tvCategoryName);

            TextView tvDescription =
                    item.findViewById(R.id.tvCategoryDescription);

            TextView tvCount =
                    item.findViewById(R.id.tvCategoryCount);

            tvIcon.setText(getCategoryIcon(category.name));
            tvName.setText(category.name);
            tvDescription.setText(category.description);
            tvCount.setText("Nhấn để xem sản phẩm");

            item.setOnClickListener(v -> {
                loadProductsByCategory(category);
            });

            layoutCategoryList.addView(item);
        }
    }

    private void loadProductsByCategory(Category category) {

        tvSelectedCategory.setVisibility(View.VISIBLE);
        tvSelectedCategory.setText("Sản phẩm: " + category.name);

        productList.clear();
        originalProductList.clear();

        productAdapter.notifyDataSetChanged();

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getProductsByCategory(category.id).enqueue(
                new Callback<List<Product>>() {
                    @Override
                    public void onResponse(
                            Call<List<Product>> call,
                            Response<List<Product>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            originalProductList.clear();
                            originalProductList.addAll(response.body());

                            applyProductFilter();

                        } else {
                            Toast.makeText(
                                    CategoriesActivity.this,
                                    "Không tải được sản phẩm",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Product>> call,
                            Throwable t) {

                        Toast.makeText(
                                CategoriesActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void applyProductFilter() {

        productList.clear();

        for (Product product : originalProductList) {

            // Lọc theo giá
            if (product.price < minPrice) {
                continue;
            }

            if (maxPrice > 0 && product.price > maxPrice) {
                continue;
            }

            // Lọc theo tình trạng
            if (!matchesCondition(product)) {
                continue;
            }

            productList.add(product);
        }

        productAdapter.notifyDataSetChanged();

        if (productList.isEmpty()) {
            Toast.makeText(
                    this,
                    "Không tìm thấy sản phẩm phù hợp",
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(
                    this,
                    "Tìm thấy " + productList.size() + " sản phẩm",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private boolean matchesCondition(Product product) {
        if (conditionIndex == 0) {
            return true;
        }

        if (product.productCondition == null) {
            return false;
        }

        String condition = product.productCondition
                .toLowerCase(Locale.ROOT)
                .trim();

        // Mới 100%
        if (conditionIndex == 1) {
            return condition.equals("mới 100%")
                    || condition.equals("moi 100%")
                    || condition.equals("new");
        }

        // Đã qua sử dụng 90-99% - Như mới
        if (conditionIndex == 2) {
            return condition.equals("đã dùng 90-99%")
                    || condition.equals("con moi")
                    || condition.equals("còn mới")
                    || condition.equals("like new")
                    || condition.equals("like_new");
        }

        // Đã qua sử dụng dưới 90% - Còn tốt
        if (conditionIndex == 3) {
            return condition.equals("dưới 90%")
                    || condition.equals("da qua su dung - tot")
                    || condition.equals("đã qua sử dụng - tốt")
                    || condition.equals("da qua su dung")
                    || condition.equals("đã qua sử dụng");
        }

        return true;
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_FILTER && resultCode == RESULT_OK
                && data != null) {

            minPrice = data.getDoubleExtra("minPrice", 0);
            maxPrice = data.getDoubleExtra("maxPrice", 0);
            conditionIndex = data.getIntExtra("conditionIndex", 0);

            if (!originalProductList.isEmpty()) {
                applyProductFilter();
            } else {
                Toast.makeText(
                        this,
                        "Bạn hãy chọn danh mục sản phẩm trước",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    private String getCategoryIcon(String name) {

        String value = name.toLowerCase(Locale.ROOT);

        if (value.contains("dien tu")) return "💻";
        if (value.contains("sach")) return "📚";
        if (value.contains("gia dung")) return "🏠";
        if (value.contains("thoi trang")) return "👕";
        if (value.contains("dung cu")) return "🧮";

        return "📦";
    }
}
