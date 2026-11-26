
package com.example.studentmarketandroid;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Category;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SellProductActivity extends AppCompatActivity {

    private EditText edtProductName;
    private EditText edtPrice;
    private EditText edtDescription;
    private Spinner spCategory;
    private LinearLayout layoutSelectedImages;
    private Button btnSell;
    private Button btnSaveDraft;

    private final List<Category> categoryList = new ArrayList<>();
    private final ArrayList<Uri> selectedImages = new ArrayList<>();

    private ActivityResultLauncher<Intent> imagePickerLauncher;

    private int sellerId = -1;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sell_product);

        edtProductName = findViewById(R.id.edtProductName);
        edtPrice = findViewById(R.id.edtPrice);
        edtDescription = findViewById(R.id.edtDescription);
        spCategory = findViewById(R.id.spCategory);
        btnSell = findViewById(R.id.btnSell);
        btnSaveDraft = findViewById(R.id.btnSaveDraft);

        layoutSelectedImages = findViewById(R.id.layoutSelectedImages);

        // LẤY ID NGƯỜI DÙNG ĐANG ĐĂNG NHẬP
        sellerId = getSharedPreferences(
                "StudentMarket",
                MODE_PRIVATE
        ).getInt("userId", -1);

        imagePickerLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {

                            if (result.getResultCode() == RESULT_OK
                                    && result.getData() != null) {

                                ArrayList<String> images =
                                        result.getData().getStringArrayListExtra(
                                                "selectedImages"
                                        );

                                selectedImages.clear();

                                if (images != null) {
                                    for (String image : images) {
                                        selectedImages.add(Uri.parse(image));
                                    }
                                }

                                displaySelectedImages();
                            }
                        }
                );

        findViewById(R.id.btnAddImage).setOnClickListener(v ->
                openImagePicker()
        );

        loadCategories();

        btnSell.setOnClickListener(v ->
                submitProduct("AVAILABLE")
        );

        btnSaveDraft.setOnClickListener(v ->
                submitProduct("HIDDEN")
        );
    }

    // MỞ MÀN HÌNH CHỌN ẢNH
    private void openImagePicker() {

        Intent intent = new Intent(
                SellProductActivity.this,
                ChooseImagesActivity.class
        );

        imagePickerLauncher.launch(intent);
    }

    // TẢI DANH MỤC TỪ API
    private void loadCategories() {

        RetrofitClient.getApiService()
                .getCategories()
                .enqueue(new Callback<List<Category>>() {

                    @Override
                    public void onResponse(
                            Call<List<Category>> call,
                            Response<List<Category>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            categoryList.clear();
                            categoryList.addAll(response.body());

                            List<String> categoryNames =
                                    new ArrayList<>();

                            for (Category category : categoryList) {
                                categoryNames.add(category.name);
                            }

                            ArrayAdapter<String> adapter =
                                    new ArrayAdapter<>(
                                            SellProductActivity.this,
                                            android.R.layout.simple_spinner_item,
                                            categoryNames
                                    );

                            adapter.setDropDownViewResource(
                                    android.R.layout.simple_spinner_dropdown_item
                            );

                            spCategory.setAdapter(adapter);

                        } else {

                            Toast.makeText(
                                    SellProductActivity.this,
                                    "Không tải được danh mục",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Category>> call,
                            Throwable t) {

                        Toast.makeText(
                                SellProductActivity.this,
                                "Lỗi kết nối khi tải danh mục",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // HIỂN THỊ ẢNH ĐÃ CHỌN
    private void displaySelectedImages() {

        layoutSelectedImages.removeAllViews();

        for (Uri uri : selectedImages) {

            ImageView imageView = new ImageView(this);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            dpToPx(88),
                            dpToPx(88)
                    );

            params.setMargins(0, 0, dpToPx(8), 0);

            imageView.setLayoutParams(params);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setImageURI(uri);

            layoutSelectedImages.addView(imageView);
        }

        TextView addImage = new TextView(this);

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(
                        dpToPx(88),
                        dpToPx(88)
                );

        addImage.setLayoutParams(addParams);
        addImage.setGravity(android.view.Gravity.CENTER);
        addImage.setText("＋ Thêm ảnh");
        addImage.setTextSize(13);
        addImage.setOnClickListener(v -> openImagePicker());

        layoutSelectedImages.addView(addImage);
    }

    // KIỂM TRA VÀ GỬI SẢN PHẨM
    private void submitProduct(String status) {

        if (isSubmitting) {
            return;
        }

        String name = edtProductName.getText().toString().trim();
        String priceText = edtPrice.getText().toString().trim();
        String description = edtDescription.getText().toString().trim();

        if (sellerId <= 0) {
            Toast.makeText(
                    this,
                    "Không xác định được tài khoản người bán. Vui lòng đăng nhập lại.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (name.isEmpty()) {
            edtProductName.setError("Vui lòng nhập tên sản phẩm");
            edtProductName.requestFocus();
            return;
        }

        if (priceText.isEmpty()) {
            edtPrice.setError("Vui lòng nhập giá bán");
            edtPrice.requestFocus();
            return;
        }

        double price;

        try {
            price = Double.parseDouble(priceText);
        } catch (NumberFormatException e) {
            edtPrice.setError("Giá bán không hợp lệ");
            return;
        }

        if (price <= 0) {
            edtPrice.setError("Giá bán phải lớn hơn 0");
            return;
        }

        if (categoryList.isEmpty()) {
            Toast.makeText(
                    this,
                    "Danh mục chưa được tải",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (status.equals("AVAILABLE") && selectedImages.isEmpty()) {
            Toast.makeText(
                    this,
                    "Vui lòng chọn ít nhất một ảnh sản phẩm",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        int selectedConditionId =
                ((android.widget.RadioGroup) findViewById(R.id.rgCondition))
                        .getCheckedRadioButtonId();

        if (selectedConditionId == -1) {
            Toast.makeText(
                    this,
                    "Vui lòng chọn tình trạng sản phẩm",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String condition =
                ((android.widget.RadioButton) findViewById(
                        selectedConditionId
                )).getText().toString();

        Category selectedCategory =
                categoryList.get(spCategory.getSelectedItemPosition());

        Map<String, Object> request = new HashMap<>();

        request.put("sellerId", sellerId);
        request.put("categoryId", selectedCategory.id);
        request.put("name", name);
        request.put("description", description);
        request.put("price", price);
        request.put("productCondition", condition);
        request.put("status", status);

        isSubmitting = true;
        btnSell.setEnabled(false);
        btnSaveDraft.setEnabled(false);

        RetrofitClient.getApiService()
                .createOrderProduct(request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()
                                && response.body() != null
                                && Boolean.TRUE.equals(
                                response.body().get("success"))) {

                            Object idObject =
                                    response.body().get("productId");

                            if (idObject == null) {
                                finishSubmitting();
                                Toast.makeText(
                                        SellProductActivity.this,
                                        "Không nhận được mã sản phẩm",
                                        Toast.LENGTH_LONG
                                ).show();
                                return;
                            }

                            int productId =
                                    Integer.parseInt(idObject.toString());

                            if (selectedImages.isEmpty()) {
                                finishSuccessfully(status);
                            } else {
                                uploadImages(productId, 0, status);
                            }

                        } else {

                            finishSubmitting();

                            Toast.makeText(
                                    SellProductActivity.this,
                                    "Không thể đăng sản phẩm",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        finishSubmitting();

                        Toast.makeText(
                                SellProductActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // TẢI ẢNH LÊN SERVER THEO THỨ TỰ
    private void uploadImages(
            int productId,
            int index,
            String status) {

        if (index >= selectedImages.size()) {
            finishSuccessfully(status);
            return;
        }

        Uri uri = selectedImages.get(index);

        try {

            InputStream inputStream =
                    getContentResolver().openInputStream(uri);

            if (inputStream == null) {
                finishSubmitting();
                Toast.makeText(
                        this,
                        "Không đọc được ảnh",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            java.io.ByteArrayOutputStream outputStream =
                    new java.io.ByteArrayOutputStream();

            byte[] buffer = new byte[8192];
            int length;

            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }

            inputStream.close();

            byte[] imageBytes = outputStream.toByteArray();

            RequestBody requestFile =
                    RequestBody.create(
                            MediaType.parse("image/*"),
                            imageBytes
                    );

            MultipartBody.Part imagePart =
                    MultipartBody.Part.createFormData(
                            "file",
                            "image_" + index + ".jpg",
                            requestFile
                    );

            RetrofitClient.getApiService()
                    .uploadProductImage(productId, imagePart)
                    .enqueue(new Callback<Map<String, Object>>() {

                        @Override
                        public void onResponse(
                                Call<Map<String, Object>> call,
                                Response<Map<String, Object>> response) {

                            if (response.isSuccessful()) {

                                uploadImages(
                                        productId,
                                        index + 1,
                                        status
                                );

                            } else {

                                finishSubmitting();

                                Toast.makeText(
                                        SellProductActivity.this,
                                        "Tải ảnh thứ " + (index + 1)
                                                + " thất bại",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }

                        @Override
                        public void onFailure(
                                Call<Map<String, Object>> call,
                                Throwable t) {

                            finishSubmitting();

                            Toast.makeText(
                                    SellProductActivity.this,
                                    "Lỗi tải ảnh: " + t.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });

        } catch (Exception e) {

            finishSubmitting();

            Toast.makeText(
                    this,
                    "Không thể xử lý ảnh",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void finishSuccessfully(String status) {

        finishSubmitting();

        Toast.makeText(
                this,
                status.equals("AVAILABLE")
                        ? "Đăng sản phẩm thành công!"
                        : "Lưu nháp thành công!",
                Toast.LENGTH_LONG
        ).show();

        finish();
    }

    private void finishSubmitting() {

        isSubmitting = false;
        btnSell.setEnabled(true);
        btnSaveDraft.setEnabled(true);
    }

    private int dpToPx(int dp) {

        return (int) (dp * getResources()
                .getDisplayMetrics().density);
    }
}
