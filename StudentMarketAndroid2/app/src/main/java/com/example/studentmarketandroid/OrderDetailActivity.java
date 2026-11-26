
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.NumberFormat;
import java.util.Locale;

public class OrderDetailActivity extends AppCompatActivity {
    TextView tvDetailPaymentMethod;
    TextView tvDetailStatus, tvDetailOrderCode;
    TextView tvDetailProductName, tvDetailProductPrice;
    TextView tvSubtotal, tvShippingFee, tvPaidTotal;
    TextView tvShippingReceiver, tvShippingAddress;

    Button btnTrackOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailOrderCode = findViewById(R.id.tvDetailOrderCode);

        tvDetailProductName = findViewById(R.id.tvDetailProductName);
        tvDetailProductPrice = findViewById(R.id.tvDetailProductPrice);

        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvShippingFee = findViewById(R.id.tvShippingFee);
        tvPaidTotal = findViewById(R.id.tvPaidTotal);

        tvShippingReceiver = findViewById(R.id.tvShippingReceiver);
        tvShippingAddress = findViewById(R.id.tvShippingAddress);
        tvDetailPaymentMethod = findViewById(R.id.tvDetailPaymentMethod);

        String paymentMethod = getIntent().getStringExtra("paymentMethod");

        if ("COD".equals(paymentMethod)) {
            tvDetailPaymentMethod.setText("Phương thức thanh toán: Thanh toán khi nhận hàng (COD)");
        } else if ("VNPAY".equals(paymentMethod)) {
            tvDetailPaymentMethod.setText("Phương thức thanh toán: VNPay");
        } else {
            tvDetailPaymentMethod.setText("Phương thức thanh toán: Chưa xác định");
        }
        btnTrackOrder = findViewById(R.id.btnTrackOrder);

        // Nhận dữ liệu từ màn hình danh sách
        int orderId = getIntent().getIntExtra("orderId", -1);
        String productName = getIntent().getStringExtra("productName");
        String status = getIntent().getStringExtra("status");
        double totalAmount = getIntent().getDoubleExtra("totalAmount", 0);
        double unitPrice = getIntent().getDoubleExtra("unitPrice", 0);

        NumberFormat formatter = NumberFormat.getInstance(
                new Locale("vi", "VN"));

        tvDetailOrderCode.setText("Mã đơn: #" + orderId);
        tvDetailProductName.setText(productName);
        tvDetailProductPrice.setText(formatter.format(unitPrice) + "đ");

        tvDetailStatus.setText(getStatusName(status));

        tvSubtotal.setText(
                "Tạm tính: " + formatter.format(unitPrice) + "đ");

        tvShippingFee.setText("Phí vận chuyển: 0đ");

        tvPaidTotal.setText(
                "Tổng tiền: " + formatter.format(totalAmount) + "đ");

        btnTrackOrder.setOnClickListener(v ->
                Toast.makeText(this,
                        "Trạng thái: " + getStatusName(status)
                                + " | Thanh toán: " + paymentMethod,
                        Toast.LENGTH_LONG).show()
        );
    }

    private String getStatusName(String status) {

        if (status == null) return "Không xác định";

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
