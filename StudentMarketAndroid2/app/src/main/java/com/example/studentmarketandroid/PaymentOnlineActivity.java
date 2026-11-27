
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PaymentOnlineActivity extends AppCompatActivity {

    private TextView tvOnlineTotal;
    private TextView tvPaymentOrderCode;
    private Button btnPaymentDone;

    private ApiService apiService;

    private int productId;
    private int userId;
    private double total;

    private String recipientName;
    private String phone;
    private String addressDetail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_online);

        tvOnlineTotal = findViewById(R.id.tvOnlineTotal);
        tvPaymentOrderCode = findViewById(R.id.tvPaymentOrderCode);
        btnPaymentDone = findViewById(R.id.btnPaymentDone);

        apiService = RetrofitClient.getApiService();

        productId = getIntent().getIntExtra("product_id", -1);
        total = getIntent().getDoubleExtra("total", 0);

        recipientName = getIntent().getStringExtra("recipientName");
        phone = getIntent().getStringExtra("phone");
        addressDetail = getIntent().getStringExtra("addressDetail");

        SharedPreferences preferences =
                getSharedPreferences("StudentMarket", MODE_PRIVATE);

        userId = preferences.getInt("userId", 1);

        DecimalFormat formatter = new DecimalFormat("#,###");
        tvOnlineTotal.setText(formatter.format(total) + "đ");

        tvPaymentOrderCode.setText("Phương thức: VNPay");

        btnPaymentDone.setOnClickListener(v -> createVnpayOrder());
    }

    private void createVnpayOrder() {

        if (productId == -1
                || recipientName == null
                || phone == null
                || addressDetail == null
                || recipientName.trim().isEmpty()
                || phone.trim().isEmpty()
                || addressDetail.trim().isEmpty()) {

            Toast.makeText(this,
                    "Thiếu thông tin đơn hàng hoặc địa chỉ nhận hàng",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnPaymentDone.setEnabled(false);
        btnPaymentDone.setText("Đang xử lý...");

        Map<String, Object> request = new HashMap<>();

        request.put("buyerId", userId);
        request.put("productId", productId);
        request.put("recipientName", recipientName);
        request.put("phone", phone);
        request.put("addressDetail", addressDetail);
        request.put("deliveryMethod", "SHIPPING");
        request.put("paymentMethod", "VNPAY");

        apiService.createOrder(request).enqueue(
                new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful() && response.body() != null) {

                            Object result = response.body().get("orderId");

                            int orderId = result instanceof Number
                                    ? ((Number) result).intValue()
                                    : -1;

                            if (orderId == -1) {

                                btnPaymentDone.setEnabled(true);
                                btnPaymentDone.setText("Tôi đã thanh toán");

                                Toast.makeText(PaymentOnlineActivity.this,
                                        "Không nhận được mã đơn hàng",
                                        Toast.LENGTH_LONG).show();
                                return;
                            }

                            Intent intent = new Intent(
                                    PaymentOnlineActivity.this,
                                    PaymentResultActivity.class
                            );

                            intent.putExtra("orderId", orderId);
                            intent.putExtra("total", total);

                            startActivity(intent);
                            finish();

                        } else {

                            btnPaymentDone.setEnabled(true);
                            btnPaymentDone.setText("Tôi đã thanh toán");

                            String errorMessage = "Không tạo được đơn hàng. Mã lỗi: "
                                    + response.code();

                            try {
                                if (response.errorBody() != null) {
                                    errorMessage += "\n"
                                            + response.errorBody().string();
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }

                            Toast.makeText(PaymentOnlineActivity.this,
                                    errorMessage,
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        btnPaymentDone.setEnabled(true);
                        btnPaymentDone.setText("Tôi đã thanh toán");

                        Toast.makeText(PaymentOnlineActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
