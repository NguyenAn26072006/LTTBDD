
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;

public class PaymentResultActivity extends AppCompatActivity {

    private TextView tvResultOrderCode;
    private TextView tvResultMethod;
    private TextView tvResultAmount;

    private Button btnViewOrder;
    private Button btnGoHomeAfterPayment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_result);

        tvResultOrderCode = findViewById(R.id.tvResultOrderCode);
        tvResultMethod = findViewById(R.id.tvResultMethod);
        tvResultAmount = findViewById(R.id.tvResultAmount);

        btnViewOrder = findViewById(R.id.btnViewOrder);
        btnGoHomeAfterPayment = findViewById(R.id.btnGoHomeAfterPayment);

        int orderId = getIntent().getIntExtra("orderId", -1);
        double total = getIntent().getDoubleExtra("total", 0);

        DecimalFormat formatter = new DecimalFormat("#,###");

        tvResultOrderCode.setText(
                "Mã đơn hàng: " + (orderId == -1 ? "Chưa có" : orderId)
        );

        tvResultMethod.setText("Phương thức: VNPay");

        tvResultAmount.setText(
                "Số tiền: " + formatter.format(total) + "đ"
        );

        btnViewOrder.setOnClickListener(v -> {
            Intent intent = new Intent(
                    PaymentResultActivity.this,
                    MyOrdersActivity.class
            );

            intent.putExtra("orderId",
                    getIntent().getIntExtra("orderId", -1));

            startActivity(intent);
            finish();
        });

        btnGoHomeAfterPayment.setOnClickListener(v -> {
            Intent intent = new Intent(
                    PaymentResultActivity.this,
                    MainActivity.class
            );
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }
}
