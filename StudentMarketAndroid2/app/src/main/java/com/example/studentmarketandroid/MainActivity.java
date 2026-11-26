
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.EditText;
import android.content.Intent;
import adapter.ProductAdapter;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;
import android.content.Intent;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import android.view.View;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);
        EditText edtSearch = findViewById(R.id.edtSearch);

        edtSearch.setFocusable(false);
        edtSearch.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SearchActivity.class);
            startActivity(intent);
        });

        TextView navSell = findViewById(R.id.navSell);

        navSell.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this,
                    SellProductActivity.class);
            startActivity(intent);
        });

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
        TextView tvHomeBook = findViewById(R.id.tvHomeBook);
        TextView tvHomeLaptop = findViewById(R.id.tvHomeLaptop);
        TextView tvHomePhone = findViewById(R.id.tvHomePhone);
        TextView tvHomeStudy = findViewById(R.id.tvHomeStudy);

        View.OnClickListener openCategories = v -> {
            Intent intent = new Intent(MainActivity.this, CategoriesActivity.class);
            startActivity(intent);
        };

        tvHomeBook.setOnClickListener(openCategories);
        tvHomeLaptop.setOnClickListener(openCategories);
        tvHomePhone.setOnClickListener(openCategories);
        tvHomeStudy.setOnClickListener(openCategories);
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
            public void onFailure(Call<List<Product>> call, Throwable t) {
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
