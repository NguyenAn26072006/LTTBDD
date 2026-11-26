
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Address;
import com.example.studentmarketandroid.model.Product;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PaymentActivity extends AppCompatActivity {

    private TextView tvPaymentProductName;
    private TextView tvPaymentAddress;
    private TextView tvPaymentTotal;

    private RadioGroup rgPaymentMethod;
    private Button btnConfirmPaymentMethod;

    private ApiService apiService;

    private int productId;
    private int addressId;
    private int userId;

    private Product currentProduct;
    private Address currentAddress;

    private double shippingFee = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_method);

        tvPaymentProductName = findViewById(R.id.tvPaymentProductName);
        tvPaymentAddress = findViewById(R.id.tvPaymentAddress);
        tvPaymentTotal = findViewById(R.id.tvPaymentTotal);

        rgPaymentMethod = findViewById(R.id.rgPaymentMethod);
        btnConfirmPaymentMethod = findViewById(R.id.btnConfirmPaymentMethod);

        apiService = RetrofitClient.getApiService();

        productId = getIntent().getIntExtra("product_id", -1);
        addressId = getIntent().getIntExtra("address_id", -1);

        SharedPreferences preferences =
                getSharedPreferences("StudentMarket", MODE_PRIVATE);

        userId = preferences.getInt("userId", 1);

        if (productId == -1 || addressId == -1) {
            Toast.makeText(this,
                    "Thiếu thông tin sản phẩm hoặc địa chỉ",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnConfirmPaymentMethod.setEnabled(false);

        loadProduct();
        loadAddress();

        btnConfirmPaymentMethod.setOnClickListener(v -> createOrder());
    }

    private void loadProduct() {

        apiService.getProductById(productId).enqueue(new Callback<Product>() {
            @Override
            public void onResponse(
                    Call<Product> call,
                    Response<Product> response) {

                if (response.isSuccessful() && response.body() != null) {

                    currentProduct = response.body();

                    tvPaymentProductName.setText(currentProduct.name);

                    displayTotal();

                    checkReady();
                } else {
                    Toast.makeText(PaymentActivity.this,
                            "Không tải được sản phẩm",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Product> call, Throwable t) {
                Toast.makeText(PaymentActivity.this,
                        "Lỗi tải sản phẩm: " + t.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadAddress() {

        apiService.getUserAddresses(userId).enqueue(
                new Callback<List<Address>>() {

                    @Override
                    public void onResponse(
                            Call<List<Address>> call,
                            Response<List<Address>> response) {

                        if (response.isSuccessful() && response.body() != null) {

                            for (Address address : response.body()) {

                                if (address.id == addressId) {
                                    currentAddress = address;
                                    break;
                                }
                            }

                            if (currentAddress != null) {

                                tvPaymentAddress.setText(
                                        "Người nhận: " + currentAddress.recipientName
                                                + "\nSố điện thoại: " + currentAddress.phone
                                                + "\nĐịa chỉ: " + currentAddress.addressDetail
                                );

                                checkReady();

                            } else {
                                Toast.makeText(PaymentActivity.this,
                                        "Không tìm thấy địa chỉ đã chọn",
                                        Toast.LENGTH_SHORT).show();
                            }

                        } else {
                            Toast.makeText(PaymentActivity.this,
                                    "Không tải được địa chỉ",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Address>> call,
                            Throwable t) {

                        Toast.makeText(PaymentActivity.this,
                                "Lỗi tải địa chỉ: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayTotal() {

        DecimalFormat formatter = new DecimalFormat("#,###");

        double total = currentProduct.price + shippingFee;

        tvPaymentTotal.setText(
                "Tổng thanh toán: " + formatter.format(total) + "đ"
        );
    }

    private void checkReady() {

        if (currentProduct != null && currentAddress != null) {
            btnConfirmPaymentMethod.setEnabled(true);
        }
    }

    private void createOrder() {

        int selectedId = rgPaymentMethod.getCheckedRadioButtonId();

        if (selectedId == -1) {
            Toast.makeText(this,
                    "Vui lòng chọn phương thức thanh toán",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String paymentMethod;

        if (selectedId == R.id.rbCod) {
            paymentMethod = "COD";
        } else if (selectedId == R.id.rbVnpay) {

            Intent intent = new Intent(
                    PaymentActivity.this,
                    PaymentOnlineActivity.class
            );

            intent.putExtra("product_id", productId);
            intent.putExtra("address_id", addressId);
            intent.putExtra("user_id", userId);
            intent.putExtra("total", currentProduct.price + shippingFee);
            intent.putExtra("product_name", currentProduct.name);

            startActivity(intent);
            return;

        }
        else {
            Toast.makeText(this,
                    "Phương thức thanh toán không hợp lệ",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> request = new HashMap<>();

        request.put("buyerId", userId);
        request.put("productId", productId);
        request.put("addressId", addressId);
        request.put("deliveryMethod", "SHIPPING");
        request.put("paymentMethod", paymentMethod);

        btnConfirmPaymentMethod.setEnabled(false);

        apiService.createOrder(request).enqueue(
                new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful() && response.body() != null) {

                            Object orderId = response.body().get("orderId");

                            Toast.makeText(PaymentActivity.this,
                                    "Đặt hàng thành công! Mã đơn: " + orderId,
                                    Toast.LENGTH_LONG).show();

                            Intent intent = new Intent(
                                    PaymentActivity.this,
                                    MyOrdersActivity.class
                            );

                            startActivity(intent);
                            finish();

                        } else {

                            btnConfirmPaymentMethod.setEnabled(true);

                            String errorMessage = "Mã lỗi: " + response.code();

                            try {
                                if (response.errorBody() != null) {
                                    errorMessage += "\n" + response.errorBody().string();
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }

                            Toast.makeText(
                                    PaymentActivity.this,
                                    errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        btnConfirmPaymentMethod.setEnabled(true);

                        Toast.makeText(PaymentActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
