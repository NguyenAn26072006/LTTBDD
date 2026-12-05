
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;
import com.example.studentmarketandroid.model.Seller;
import com.example.studentmarketandroid.repository.ChatRepository;

import java.text.DecimalFormat;
import java.util.Map;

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

    private int currentProductId;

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

        TextView tvDetailBack = findViewById(R.id.tvDetailBack);
        tvDetailBack.setOnClickListener(v -> finish());

        int productId = getIntent().getIntExtra("product_id", -1);
        currentProductId = productId;

        if (productId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy sản phẩm",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadProductDetail(productId);
        loadProductSeller(productId);

        // NHẮN TIN NGƯỜI BÁN
        btnMessageSeller.setOnClickListener(v ->
                openConversation(productId)
        );

        // MUA NGAY
        btnBuyNow.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ProductDetailActivity.this,
                    CheckoutActivity.class
            );

            intent.putExtra("product_id", productId);

            startActivity(intent);
        });
    }

    // ================= MỞ CUỘC TRÒ CHUYỆN =================

    private void openConversation(int productId) {

        btnMessageSeller.setEnabled(false);
        btnMessageSeller.setText("Đang kết nối...");

        ChatRepository.createConversation(
                productId,
                new ChatRepository.ChatCallback() {

                    @Override
                    public void onSuccess(Map<String, Object> result) {

                        btnMessageSeller.setEnabled(true);
                        btnMessageSeller.setText("Nhắn tin");

                        Object conversationIdValue =
                                result.get("conversationId");

                        if (conversationIdValue == null) {
                            Toast.makeText(
                                    ProductDetailActivity.this,
                                    "Không nhận được mã cuộc trò chuyện",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        String conversationId =
                                conversationIdValue.toString();

                        String productName =
                                result.get("productName") != null
                                        ? result.get("productName").toString()
                                        : tvDetailName.getText().toString();

                        String sellerName =
                                result.get("sellerName") != null
                                        ? result.get("sellerName").toString()
                                        : "Người bán";

                        // Chuyển sang màn hình Chat
                        Intent intent = new Intent(
                                ProductDetailActivity.this,
                                ChatActivity.class
                        );

                        intent.putExtra(
                                "conversationId",
                                conversationId
                        );

                        intent.putExtra(
                                "productId",
                                productId
                        );

                        intent.putExtra(
                                "productName",
                                productName
                        );

                        intent.putExtra(
                                "sellerName",
                                sellerName
                        );

                        startActivity(intent);
                    }

                    @Override
                    public void onError(String message) {

                        btnMessageSeller.setEnabled(true);
                        btnMessageSeller.setText("Nhắn tin");

                        Toast.makeText(
                                ProductDetailActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    // ================= CHI TIẾT SẢN PHẨM =================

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

                    tvDetailPrice.setText(
                            formatter.format(product.price) + "₫"
                    );

                    tvDetailDescription.setText(
                            product.description == null
                                    ? "Chưa có mô tả sản phẩm"
                                    : product.description
                    );


                    String imageUrl = product.imageUrl;

                    if (imageUrl != null && !imageUrl.trim().isEmpty()) {

                        String fullImageUrl = buildImageUrl(imageUrl);

                        Glide.with(ProductDetailActivity.this)
                                .load(fullImageUrl)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .error(android.R.drawable.ic_menu_gallery)
                                .centerCrop()
                                .into(imgDetailProduct);

                    } else {
                        Glide.with(ProductDetailActivity.this)
                                .load(android.R.drawable.ic_menu_gallery)
                                .into(imgDetailProduct);
                    }

                } else {

                    Toast.makeText(
                            ProductDetailActivity.this,
                            "Không lấy được chi tiết sản phẩm",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<Product> call, Throwable t) {

                Toast.makeText(
                        ProductDetailActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // ================= THÔNG TIN NGƯỜI BÁN =================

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

    private String buildImageUrl(String originalUrl) {
        if (originalUrl == null || originalUrl.trim().isEmpty()) {
            return null;
        }
        String trimmedUrl = originalUrl.trim();
        String baseUrl = RetrofitClient.getBaseUrl();
        if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
            android.net.Uri imageUri = android.net.Uri.parse(trimmedUrl);
            String host = imageUri.getHost();
            if ("localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equalsIgnoreCase(host)
                    || "10.0.2.2".equalsIgnoreCase(host)
                    || (host != null && host.endsWith(".trycloudflare.com"))) {
                String path = imageUri.getEncodedPath();
                String resolvedPath = path == null ? "" : (path.startsWith("/") ? path.substring(1) : path);
                String resultUrl = baseUrl + resolvedPath;
                if (imageUri.getEncodedQuery() != null) {
                    resultUrl += "?" + imageUri.getEncodedQuery();
                }
                return resultUrl;
            }
            return trimmedUrl;
        }
        String cleanPath = trimmedUrl.startsWith("/") ? trimmedUrl.substring(1) : trimmedUrl;
        return baseUrl + cleanPath;
    }
}
