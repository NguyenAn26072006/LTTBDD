
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;
import com.example.studentmarketandroid.model.Seller;
import java.text.DecimalFormat;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductDetailActivity extends AppCompatActivity {

    private ImageView imgDetailProduct;
    private TextView tvDetailName;
    private TextView tvSellerName;
    private TextView tvSellerInfo;
    private TextView tvDetailPrice;
    private TextView tvDetailDescription;
    private Button btnMessageSeller;
    private Button btnBuyNow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        imgDetailProduct = findViewById(R.id.imgDetailProduct);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailPrice = findViewById(R.id.tvDetailPrice);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        btnMessageSeller = findViewById(R.id.btnMessageSeller);
        btnBuyNow = findViewById(R.id.btnBuyNow);
        tvSellerName = findViewById(R.id.tvSellerName);
        tvSellerInfo = findViewById(R.id.tvSellerInfo);
        int productId = getIntent().getIntExtra("product_id", -1);

        if (productId == -1) {
            Toast.makeText(this, "Không tìm thấy sản phẩm",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadProductDetail(productId);
        loadProductSeller(productId);

        btnMessageSeller.setOnClickListener(v ->
                Toast.makeText(this, "Chức năng nhắn tin đang phát triển",
                        Toast.LENGTH_SHORT).show()
        );

        btnBuyNow.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ProductDetailActivity.this,
                    CheckoutActivity.class
            );

            intent.putExtra("product_id", productId);

            startActivity(intent);
        });
    }

    private void loadProductDetail(int productId) {
        ApiService apiService = RetrofitClient.getApiService();

        apiService.getProductById(productId).enqueue(new Callback<Product>() {
            @Override
            public void onResponse(
                    Call<Product> call,
                    Response<Product> response) {

                if (response.isSuccessful() && response.body() != null) {
                    Product product = response.body();

                    tvDetailName.setText(product.name);

                    DecimalFormat formatter = new DecimalFormat("#,###");
                    tvDetailPrice.setText(formatter.format(product.price) + "₫");

                    tvDetailDescription.setText(
                            product.description == null
                                    ? "Chưa có mô tả sản phẩm"
                                    : product.description
                    );

                    if (product.imageUrl != null
                            && !product.imageUrl.isEmpty()) {

                        String imageUrl =
                                "http://10.0.2.2:8080"+ product.imageUrl;

                        Glide.with(ProductDetailActivity.this)
                                .load(imageUrl)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .error(android.R.drawable.ic_menu_gallery)
                                .centerCrop()
                                .into(imgDetailProduct);
                    }
                } else {
                    Toast.makeText(ProductDetailActivity.this,
                            "Không lấy được chi tiết sản phẩm",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Product> call, Throwable t) {
                Toast.makeText(ProductDetailActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadProductSeller(int productId) {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getProductSeller(productId).enqueue(new Callback<Seller>() {

            @Override
            public void onResponse(
                    Call<Seller> call,
                    Response<Seller> response) {

                if (response.isSuccessful() && response.body() != null) {

                    Seller seller = response.body();

                    tvSellerName.setText(
                            "👤 " + seller.fullName
                    );

                    StringBuilder info = new StringBuilder();

                    if (seller.university != null
                            && !seller.university.isEmpty()) {
                        info.append(seller.university).append("\n");
                    }

                    if (seller.phone != null
                            && !seller.phone.isEmpty()) {
                        info.append("Số điện thoại: ")
                                .append(seller.phone)
                                .append("\n");
                    }

                    if (seller.createdAt != null) {
                        info.append("Ngày tham gia: ")
                                .append(seller.createdAt);
                    }

                    tvSellerInfo.setText(info.toString());

                    if (seller.avatarUrl != null
                            && !seller.avatarUrl.isEmpty()) {

                        String avatarUrl =
                                "http://10.0.2.2:8080" + seller.avatarUrl;

                        // Nếu sau này giao diện có ImageView avatar,
                        // có thể dùng Glide để hiển thị ảnh đại diện.
                    }

                } else {
                    tvSellerName.setText("Thông tin người bán");
                    tvSellerInfo.setText(
                            "Chưa có thông tin người bán"
                    );
                }
            }

            @Override
            public void onFailure(Call<Seller> call, Throwable t) {
                tvSellerInfo.setText(
                        "Không thể tải thông tin người bán"
                );
            }
        });
    }

}
