package com.example.studentmarketandroid;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.model.Category;
import com.example.studentmarketandroid.model.Product;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditProductActivity extends AppCompatActivity {

    private ImageView imgEditProduct;
    private EditText edtEditName, edtEditPrice, edtEditDescription;
    private Spinner spEditCategory;
    private RadioGroup rgEditCondition;
    private RadioButton rbEditNew, rbEditGood, rbEditUsed;
    private TextView tvEditCurrentStatus;
    private TextView btnChangeStatus, btnDeleteFromEdit;
    private Button btnSaveChanges;

    private ApiService apiService;

    private int productId;
    private int sellerId;

    private Product currentProduct;
    private List<Category> categoryList = new ArrayList<>();

    private String currentStatus = "AVAILABLE";
    private boolean categoriesLoaded = false;
    private boolean productLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_product);

        apiService = RetrofitClient.getApiService();

        productId = getIntent().getIntExtra("productId", -1);

        sellerId = getSharedPreferences("StudentMarket", MODE_PRIVATE)
                .getInt("userId", -1);

        if (productId == -1 || sellerId == -1) {
            Toast.makeText(this, "Không tìm thấy thông tin sản phẩm hoặc người bán",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        initViews();
        setupButtons();

        loadCategories();
        loadProduct();
    }

    private void initViews() {
        imgEditProduct = findViewById(R.id.imgEditProduct);

        edtEditName = findViewById(R.id.edtEditName);
        edtEditPrice = findViewById(R.id.edtEditPrice);
        edtEditDescription = findViewById(R.id.edtEditDescription);

        spEditCategory = findViewById(R.id.spEditCategory);

        rgEditCondition = findViewById(R.id.rgEditCondition);
        rbEditNew = findViewById(R.id.rbEditNew);
        rbEditGood = findViewById(R.id.rbEditGood);
        rbEditUsed = findViewById(R.id.rbEditUsed);

        tvEditCurrentStatus = findViewById(R.id.tvEditCurrentStatus);

        btnChangeStatus = findViewById(R.id.btnChangeStatus);
        btnDeleteFromEdit = findViewById(R.id.btnDeleteFromEdit);
        btnSaveChanges = findViewById(R.id.btnSaveChanges);
    }

    private void setupButtons() {
        btnChangeStatus.setOnClickListener(v -> showStatusDialog());

        btnSaveChanges.setOnClickListener(v -> saveChanges());

        btnDeleteFromEdit.setOnClickListener(v -> confirmDelete());
    }

    // Tải danh mục
    private void loadCategories() {
        apiService.getCategories().enqueue(new Callback<List<Category>>() {
            @Override
            public void onResponse(Call<List<Category>> call,
                                   Response<List<Category>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    categoryList = response.body();

                    List<String> names = new ArrayList<>();
                    for (Category category : categoryList) {
                        names.add(category.name);
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            EditProductActivity.this,
                            android.R.layout.simple_spinner_item,
                            names
                    );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                    );

                    spEditCategory.setAdapter(adapter);

                    categoriesLoaded = true;
                    fillFormIfReady();
                } else {
                    Toast.makeText(EditProductActivity.this,
                            "Không tải được danh mục",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Category>> call, Throwable t) {
                Toast.makeText(EditProductActivity.this,
                        "Lỗi tải danh mục: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // Tải thông tin sản phẩm
    private void loadProduct() {
        apiService.getProductById(productId).enqueue(new Callback<Product>() {
            @Override
            public void onResponse(Call<Product> call,
                                   Response<Product> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentProduct = response.body();
                    productLoaded = true;

                    currentStatus = currentProduct.status == null
                            ? "AVAILABLE" : currentProduct.status;

                    fillFormIfReady();
                } else {
                    Toast.makeText(EditProductActivity.this,
                            "Không tải được sản phẩm",
                            Toast.LENGTH_LONG).show();
                    finish();
                }
            }

            @Override
            public void onFailure(Call<Product> call, Throwable t) {
                Toast.makeText(EditProductActivity.this,
                        "Lỗi tải sản phẩm: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // Chỉ điền form khi đã tải xong cả sản phẩm và danh mục
    private void fillFormIfReady() {
        if (!productLoaded || !categoriesLoaded) {
            return;
        }

        edtEditName.setText(currentProduct.name);

        edtEditPrice.setText(
                String.valueOf(currentProduct.price)
        );

        edtEditDescription.setText(
                currentProduct.description == null
                        ? "" : currentProduct.description
        );

        selectCategory(currentProduct.categoryId);
        selectCondition(currentProduct.productCondition);

        tvEditCurrentStatus.setText(getStatusText(currentStatus));

        String imageUrl = currentProduct.imageUrl;

        if (imageUrl != null && !imageUrl.isEmpty()) {
            imageUrl = buildImageUrl(imageUrl);

            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.sm_image_placeholder)
                    .error(R.drawable.sm_image_placeholder)
                    .into(imgEditProduct);
        }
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

    private void selectCategory(int categoryId) {
        for (int i = 0; i < categoryList.size(); i++) {
            if (categoryList.get(i).id == categoryId) {
                spEditCategory.setSelection(i);
                break;
            }
        }
    }

    private void selectCondition(String condition) {
        if (condition == null) {
            rbEditGood.setChecked(true);
            return;
        }

        if (condition.contains("100") || condition.toLowerCase().contains("mới")) {
            rbEditNew.setChecked(true);
        } else if (condition.contains("90")) {
            rbEditGood.setChecked(true);
        } else {
            rbEditUsed.setChecked(true);
        }
    }

    // Đổi trạng thái tin đăng
    private void showStatusDialog() {
        String[] statusNames = {
                "Đang bán",
                "Tạm ẩn"
        };

        String[] statusValues = {
                "AVAILABLE",
                "HIDDEN"
        };

        new AlertDialog.Builder(this)
                .setTitle("Chọn trạng thái tin đăng")
                .setItems(statusNames, (dialog, which) -> {
                    currentStatus = statusValues[which];
                    tvEditCurrentStatus.setText(
                            getStatusText(currentStatus)
                    );
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Lưu chỉnh sửa
    private void saveChanges() {
        String name = edtEditName.getText().toString().trim();
        String priceText = edtEditPrice.getText().toString().trim();
        String description = edtEditDescription.getText().toString().trim();

        if (name.isEmpty()) {
            edtEditName.setError("Vui lòng nhập tên sản phẩm");
            edtEditName.requestFocus();
            return;
        }

        if (priceText.isEmpty()) {
            edtEditPrice.setError("Vui lòng nhập giá sản phẩm");
            edtEditPrice.requestFocus();
            return;
        }

        double price;

        try {
            price = Double.parseDouble(priceText.replace(",", ""));
        } catch (NumberFormatException e) {
            edtEditPrice.setError("Giá sản phẩm không hợp lệ");
            return;
        }

        if (price <= 0) {
            edtEditPrice.setError("Giá phải lớn hơn 0");
            return;
        }

        if (spEditCategory.getSelectedItemPosition() < 0
                || categoryList.isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn danh mục",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int checkedId = rgEditCondition.getCheckedRadioButtonId();

        if (checkedId == -1) {
            Toast.makeText(this, "Vui lòng chọn tình trạng sản phẩm",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String condition;

        if (checkedId == R.id.rbEditNew) {
            condition = "Mới 100%";
        } else if (checkedId == R.id.rbEditGood) {
            condition = "Đã dùng 90-99%";
        } else {
            condition = "Dưới 90%";
        }

        int categoryId = categoryList.get(
                spEditCategory.getSelectedItemPosition()
        ).id;

        Map<String, Object> request = new HashMap<>();
        request.put("name", name);
        request.put("categoryId", categoryId);
        request.put("price", price);
        request.put("description", description);
        request.put("productCondition", condition);
        request.put("status", currentStatus);

        btnSaveChanges.setEnabled(false);

        apiService.updateProduct(productId, sellerId, request)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call,
                                           Response<Map<String, Object>> response) {
                        btnSaveChanges.setEnabled(true);

                        if (response.isSuccessful()) {
                            Toast.makeText(EditProductActivity.this,
                                    "Cập nhật sản phẩm thành công",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(EditProductActivity.this,
                                    "Cập nhật thất bại. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call,
                                          Throwable t) {
                        btnSaveChanges.setEnabled(true);

                        Toast.makeText(EditProductActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Xác nhận xóa
    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa tin đăng?")
                .setMessage("Bạn có chắc chắn muốn xóa sản phẩm này không?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> deleteProduct())
                .show();
    }

    private void deleteProduct() {
        btnDeleteFromEdit.setEnabled(false);

        apiService.deleteProduct(productId, sellerId)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call,
                                           Response<Map<String, Object>> response) {
                        btnDeleteFromEdit.setEnabled(true);

                        if (response.isSuccessful()) {
                            Toast.makeText(EditProductActivity.this,
                                    "Đã xóa sản phẩm",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(EditProductActivity.this,
                                    "Không thể xóa sản phẩm. Có thể sản phẩm đã phát sinh đơn hàng.",
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call,
                                          Throwable t) {
                        btnDeleteFromEdit.setEnabled(true);

                        Toast.makeText(EditProductActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private String getStatusText(String status) {
        if ("AVAILABLE".equals(status)) {
            return "Đang bán";
        } else if ("HIDDEN".equals(status)) {
            return "Tạm ẩn";
        } else if ("SOLD".equals(status)) {
            return "Đã bán";
        } else if ("RESERVED".equals(status)) {
            return "Đã đặt trước";
        }

        return status;
    }
}