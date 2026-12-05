
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderDetailActivity extends AppCompatActivity {

    TextView tvDetailPaymentMethod;
    TextView tvDetailStatus, tvDetailOrderCode;
    TextView tvDetailProductName, tvDetailProductPrice;
    TextView tvSubtotal, tvShippingFee, tvPaidTotal;
    TextView tvShippingReceiver, tvShippingAddress;

    Button btnTrackOrder, btnCancelOrder;

    private int orderId;
    private int buyerId;
    private String currentStatus = "";
    private String paymentMethod = "";

    private final NumberFormat formatter =
            NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        TextView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        TextView tvScreenTitle = findViewById(R.id.tvScreenTitle);
        tvScreenTitle.setText("Chi tiết đơn hàng");

        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailOrderCode = findViewById(R.id.tvDetailOrderCode);

        tvDetailProductName = findViewById(R.id.tvDetailProductName);
        tvDetailProductPrice = findViewById(R.id.tvDetailProductPrice);

        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvShippingFee = findViewById(R.id.tvShippingFee);
        tvPaidTotal = findViewById(R.id.tvPaidTotal);

        tvShippingReceiver = findViewById(R.id.tvShippingReceiver);
        tvShippingAddress = findViewById(R.id.tvShippingAddress);

        tvDetailPaymentMethod =
                findViewById(R.id.tvDetailPaymentMethod);

        btnTrackOrder = findViewById(R.id.btnTrackOrder);
        btnCancelOrder = findViewById(R.id.btnCancelOrder);

        orderId = getIntent().getIntExtra("orderId", -1);

        buyerId = getSharedPreferences(
                "StudentMarket", MODE_PRIVATE
        ).getInt("userId", -1);

        if (orderId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy mã đơn hàng",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvDetailOrderCode.setText("Mã đơn: #" + orderId);

        btnCancelOrder.setVisibility(View.GONE);
        btnCancelOrder.setOnClickListener(v -> showCancelDialog());

        loadOrderDetail();
    }

    private void loadOrderDetail() {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getOrderDetail(orderId).enqueue(
                new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            showOrderDetail(response.body());

                        } else {
                            Toast.makeText(
                                    OrderDetailActivity.this,
                                    "Không tải được chi tiết đơn hàng",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        Toast.makeText(
                                OrderDetailActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void showOrderDetail(Map<String, Object> order) {

        String productName = getStringValue(order, "product_name");
        currentStatus = getStringValue(order, "order_status");
        paymentMethod = getStringValue(order, "payment_method");

        double unitPrice = getDoubleValue(order, "unit_price");
        double totalAmount = getDoubleValue(order, "total_amount");
        double shippingFee = getDoubleValue(order, "shipping_fee");
        int quantity = getIntValue(order, "quantity");

        tvDetailProductName.setText(
                productName.isEmpty()
                        ? "Không có tên sản phẩm"
                        : productName
        );

        tvDetailProductPrice.setText(
                formatter.format(unitPrice) + "đ"
        );

        tvDetailStatus.setText(getStatusName(currentStatus));

        tvSubtotal.setText(
                "Tạm tính: " +
                        formatter.format(unitPrice * quantity) + "đ"
        );

        tvShippingFee.setText(
                "Phí vận chuyển: " +
                        formatter.format(shippingFee) + "đ"
        );

        tvPaidTotal.setText(
                "Tổng tiền: " +
                        formatter.format(totalAmount) + "đ"
        );

        if ("COD".equalsIgnoreCase(paymentMethod)) {
            tvDetailPaymentMethod.setText(
                    "Phương thức thanh toán: Thanh toán khi nhận hàng (COD)"
            );
        } else if ("VNPAY".equalsIgnoreCase(paymentMethod)) {
            tvDetailPaymentMethod.setText(
                    "Phương thức thanh toán: VNPay"
            );
        } else {
            tvDetailPaymentMethod.setText(
                    "Phương thức thanh toán: Chưa xác định"
            );
        }

        String receiver = getStringValue(order, "shipping_receiver");
        String address = getStringValue(order, "shipping_address");
        String meetupLocation = getStringValue(order, "meetup_location");

        if ("SHIPPING".equalsIgnoreCase(
                getStringValue(order, "delivery_method"))) {

            tvShippingReceiver.setText(
                    "Người nhận: " +
                            (receiver.isEmpty()
                                    ? "Chưa có thông tin" : receiver)
            );

            tvShippingAddress.setText(
                    "Địa chỉ: " +
                            (address.isEmpty()
                                    ? "Chưa có thông tin" : address)
            );

        } else {

            tvShippingReceiver.setText("Hình thức: Gặp mặt trực tiếp");

            tvShippingAddress.setText(
                    "Địa điểm: " +
                            (meetupLocation.isEmpty()
                                    ? "Chưa có thông tin"
                                    : meetupLocation)
            );
        }

        // Chỉ hiện nút hủy với các trạng thái được phép
        if ("PENDING".equals(currentStatus)
                || "CONFIRMED".equals(currentStatus)
                || "PREPARING".equals(currentStatus)) {

            btnCancelOrder.setVisibility(View.VISIBLE);

        } else {
            btnCancelOrder.setVisibility(View.GONE);
        }

        btnTrackOrder.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Trạng thái: " + getStatusName(currentStatus)
                                + " | Thanh toán: " + paymentMethod,
                        Toast.LENGTH_LONG
                ).show()
        );
    }

    private void showCancelDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Hủy đơn hàng?")
                .setMessage("Bạn có chắc chắn muốn hủy đơn hàng này không?")
                .setNegativeButton("Không", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Xác nhận hủy", (dialog, which) ->
                        cancelOrder()
                )
                .show();
    }

    private void cancelOrder() {

        if (buyerId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy thông tin người mua",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> body = new HashMap<>();
        body.put("buyerId", buyerId);

        btnCancelOrder.setEnabled(false);

        ApiService apiService = RetrofitClient.getApiService();

        apiService.cancelOrder(orderId, body).enqueue(
                new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        btnCancelOrder.setEnabled(true);

                        if (response.isSuccessful()
                                && response.body() != null
                                && Boolean.TRUE.equals(
                                response.body().get("success"))) {

                            Toast.makeText(
                                    OrderDetailActivity.this,
                                    "Hủy đơn hàng thành công",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadOrderDetail();

                        } else {
                            String message = "Không thể hủy đơn hàng";

                            if (response.body() != null) {
                                String serverMessage =
                                        getStringValue(response.body(), "message");

                                if (!serverMessage.isEmpty()) {
                                    message = serverMessage;
                                }
                            }

                            Toast.makeText(
                                    OrderDetailActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            loadOrderDetail();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        btnCancelOrder.setEnabled(true);

                        Toast.makeText(
                                OrderDetailActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private String getStringValue(
            Map<String, Object> data,
            String key) {

        Object value = data.get(key);

        if (value == null) {
            return "";
        }

        return String.valueOf(value);
    }

    private double getDoubleValue(
            Map<String, Object> data,
            String key) {

        try {
            Object value = data.get(key);

            if (value == null) {
                return 0;
            }

            return Double.parseDouble(value.toString());

        } catch (Exception e) {
            return 0;
        }
    }

    private int getIntValue(
            Map<String, Object> data,
            String key) {

        return (int) getDoubleValue(data, key);
    }

    private String getStatusName(String status) {

        if (status == null) {
            return "Không xác định";
        }

        switch (status) {
            case "PENDING":
                return "Chờ xác nhận";

            case "CONFIRMED":
                return "Đã xác nhận";

            case "PREPARING":
                return "Đang chuẩn bị";

            case "SHIPPING":
                return "Đang giao";

            case "READY_FOR_PICKUP":
                return "Chờ nhận hàng";

            case "COMPLETED":
                return "Đã giao";

            case "CANCELLED":
                return "Đã hủy";

            default:
                return status;
        }
    }
}
