
package com.example.studentmarketadmin;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.DialogInterface;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.studentmarketadmin.api.AdminApiService;
import com.example.studentmarketadmin.api.RetrofitClient;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminProductDetailActivity extends AppCompatActivity {

    private ImageView ivProduct;
    private TextView tvName, tvPrice, tvSeller;
    private TextView tvCategory, tvCondition, tvStatus, tvDescription;

    private Button btnHideProduct, btnDeleteProduct;

    private AdminApiService apiService;

    private int productId;
    private String productStatus;
    private String imageUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_product_detail);

        apiService = RetrofitClient.getApiService();

        initViews();
        receiveProductData();

        findViewById(R.id.btnBackProductDetail)
                .setOnClickListener(v -> finish());

        btnHideProduct.setOnClickListener(v -> changeProductStatus());

        btnDeleteProduct.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void initViews() {
        ivProduct = findViewById(R.id.ivDetailProduct);

        tvName = findViewById(R.id.tvDetailProductName);
        tvPrice = findViewById(R.id.tvDetailProductPrice);
        tvSeller = findViewById(R.id.tvDetailProductSeller);

        tvCategory = findViewById(R.id.tvDetailProductCategory);
        tvCondition = findViewById(R.id.tvDetailProductCondition);
        tvStatus = findViewById(R.id.tvDetailProductStatus);
        tvDescription = findViewById(R.id.tvDetailProductDescription);

        btnHideProduct = findViewById(R.id.btnHideProduct);
        btnDeleteProduct = findViewById(R.id.btnDeleteProduct);
    }

    private void receiveProductData() {
        productId = getIntent().getIntExtra("product_id", -1);

        String name = getIntent().getStringExtra("product_name");
        String price = getIntent().getStringExtra("product_price");
        String seller = getIntent().getStringExtra("seller_name");
        String category = getIntent().getStringExtra("category_name");
        String condition = getIntent().getStringExtra("product_condition");

        productStatus = getIntent().getStringExtra("product_status");

        String description = getIntent().getStringExtra("product_description");
        imageUrl = getIntent().getStringExtra("product_image");

        tvName.setText(valueOrDefault(name, "Chưa có tên"));
        tvPrice.setText(formatPrice(price));
        tvSeller.setText(valueOrDefault(seller, "Không rõ người bán"));

        tvCategory.setText(valueOrDefault(category, "Chưa phân loại"));
        tvCondition.setText(valueOrDefault(condition, "Chưa cập nhật"));
        tvDescription.setText(valueOrDefault(description, "Chưa có mô tả"));

        productStatus = valueOrDefault(productStatus, "AVAILABLE")
                .toUpperCase(Locale.ROOT);

        updateStatusUI();
        loadProductImage();

        if (productId == -1) {
            btnHideProduct.setEnabled(false);
            btnDeleteProduct.setEnabled(false);

            Toast.makeText(this,
                    "Không nhận được mã sản phẩm",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String valueOrDefault(String value, String defaultValue) {
        if (value == null || value.trim().isEmpty()
                || value.equalsIgnoreCase("null")) {
            return defaultValue;
        }

        return value;
    }

    private String formatPrice(String price) {
        if (price == null || price.trim().isEmpty()) {
            return "Chưa có giá";
        }

        try {
            double amount = Double.parseDouble(price);

            NumberFormat formatter =
                    NumberFormat.getInstance(new Locale("vi", "VN"));

            return formatter.format(amount) + " đ";

        } catch (Exception e) {
            return price + " đ";
        }
    }

    private void loadProductImage() {
        if (imageUrl == null || imageUrl.trim().isEmpty()
                || imageUrl.equalsIgnoreCase("null")) {

            ivProduct.setImageResource(R.drawable.admin_avatar);
            return;
        }

        String fullUrl = imageUrl;

        if (imageUrl.startsWith("/")) {
            fullUrl = RetrofitClient.getBaseUrl()
                    + imageUrl.substring(1);

        } else if (!imageUrl.startsWith("http")) {
            fullUrl = RetrofitClient.getBaseUrl() + imageUrl;
        }

        Glide.with(this)
                .load(fullUrl)
                .placeholder(R.drawable.admin_avatar)
                .error(R.drawable.admin_avatar)
                .centerCrop()
                .into(ivProduct);
    }

    private void updateStatusUI() {
        tvStatus.setText(productStatus);

        if ("AVAILABLE".equals(productStatus)) {

            tvStatus.setTextColor(
                    getResources().getColor(R.color.admin_green));

            btnHideProduct.setText("Ẩn sản phẩm");
            btnHideProduct.setEnabled(true);

        } else if ("HIDDEN".equals(productStatus)) {

            tvStatus.setTextColor(
                    getResources().getColor(R.color.admin_red));

            btnHideProduct.setText("Hiện sản phẩm");
            btnHideProduct.setEnabled(true);

        } else {

            tvStatus.setTextColor(
                    getResources().getColor(R.color.admin_orange));

            btnHideProduct.setText("Không thể thay đổi trạng thái");
            btnHideProduct.setEnabled(false);
        }
    }

    // Ẩn hoặc hiện sản phẩm
    private void changeProductStatus() {
        if (productId == -1) {
            return;
        }

        String newStatus;

        if ("AVAILABLE".equals(productStatus)) {
            newStatus = "HIDDEN";

        } else if ("HIDDEN".equals(productStatus)) {
            newStatus = "AVAILABLE";

        } else {
            return;
        }

        Map<String, String> request = new HashMap<>();
        request.put("status", newStatus);

        btnHideProduct.setEnabled(false);

        apiService.updateAdminProductStatus(productId, request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        btnHideProduct.setEnabled(true);

                        if (response.isSuccessful()) {

                            productStatus = newStatus;
                            updateStatusUI();

                            Toast.makeText(
                                    AdminProductDetailActivity.this,
                                    "Cập nhật trạng thái thành công",
                                    Toast.LENGTH_SHORT
                            ).show();

                        } else {

                            Toast.makeText(
                                    AdminProductDetailActivity.this,
                                    "Không thể cập nhật sản phẩm",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        btnHideProduct.setEnabled(true);

                        Toast.makeText(
                                AdminProductDetailActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Hiện hộp thoại xác nhận xóa
    private void showDeleteConfirmation() {

        new AlertDialog.Builder(this)
                .setTitle("Xóa sản phẩm?")
                .setMessage(
                        "Bạn có chắc chắn muốn xóa sản phẩm \""
                                + tvName.getText().toString()
                                + "\" không?"
                )
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa",
                        (dialog, which) -> deleteProduct())
                .show();
    }

    // Gọi API xóa sản phẩm
    private void deleteProduct() {

        if (productId == -1) {
            return;
        }

        btnDeleteProduct.setEnabled(false);
        btnHideProduct.setEnabled(false);

        apiService.deleteAdminProduct(productId)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        btnDeleteProduct.setEnabled(true);
                        btnHideProduct.setEnabled(true);

                        if (response.isSuccessful()) {

                            Toast.makeText(
                                    AdminProductDetailActivity.this,
                                    "Xóa sản phẩm thành công",
                                    Toast.LENGTH_SHORT
                            ).show();

                            setResult(RESULT_OK);
                            finish();

                        } else {

                            Toast.makeText(
                                    AdminProductDetailActivity.this,
                                    "Không thể xóa sản phẩm. Có thể sản phẩm đã có đơn hàng hoặc đánh giá.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        btnDeleteProduct.setEnabled(true);
                        btnHideProduct.setEnabled(true);

                        Toast.makeText(
                                AdminProductDetailActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
