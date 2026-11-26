
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Address;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddressDeliveryActivity extends AppCompatActivity {

    private RadioGroup rgAddresses;
    private TextView tvNoAddress;
    private Button btnContinuePayment;

    private int selectedAddressId = -1;
    private int productId;
    private int userId;

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_address_delivery);

        rgAddresses = findViewById(R.id.rgAddresses);
        tvNoAddress = findViewById(R.id.tvNoAddress);
        btnContinuePayment = findViewById(R.id.btnContinuePayment);

        apiService = RetrofitClient.getApiService();

        productId = getIntent().getIntExtra("product_id", -1);

        SharedPreferences preferences =
                getSharedPreferences("StudentMarket", MODE_PRIVATE);

        userId = preferences.getInt("userId", 1);

        if (productId == -1) {
            Toast.makeText(this, "Không tìm thấy sản phẩm",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadAddresses();

        btnContinuePayment.setOnClickListener(v -> {
            if (selectedAddressId == -1) {
                Toast.makeText(this, "Vui lòng chọn địa chỉ nhận hàng",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(
                    AddressDeliveryActivity.this,
                    PaymentActivity.class
            );

            intent.putExtra("product_id", productId);
            intent.putExtra("address_id", selectedAddressId);
            startActivity(intent);
        });
    }

    private void loadAddresses() {

        Toast.makeText(this, "User ID: " + userId,
                Toast.LENGTH_LONG).show();

        apiService.getUserAddresses(userId).enqueue(new Callback<List<Address>>() {

            @Override
            public void onResponse(
                    Call<List<Address>> call,
                    Response<List<Address>> response) {

                rgAddresses.removeAllViews();
                selectedAddressId = -1;

                if (response.isSuccessful() && response.body() != null) {

                    List<Address> addresses = response.body();

                    if (addresses.isEmpty()) {
                        tvNoAddress.setVisibility(View.VISIBLE);
                        tvNoAddress.setText("Bạn chưa có địa chỉ nhận hàng.");
                        return;
                    }

                    tvNoAddress.setVisibility(View.GONE);

                    for (Address address : addresses) {

                        RadioButton radioButton =
                                new RadioButton(AddressDeliveryActivity.this);

                        radioButton.setText(
                                address.recipientName + "\n"
                                        + address.phone + "\n"
                                        + address.addressDetail
                        );

                        radioButton.setTextSize(15);
                        radioButton.setPadding(12, 20, 12, 20);
                        radioButton.setId(View.generateViewId());

                        rgAddresses.addView(radioButton);

                        radioButton.setOnClickListener(v ->
                                selectedAddressId = address.id
                        );

                        if (selectedAddressId == -1) {
                            radioButton.setChecked(true);
                            selectedAddressId = address.id;
                        }
                    }

                } else {
                    tvNoAddress.setVisibility(View.VISIBLE);
                    tvNoAddress.setText("API lỗi: " + response.code());

                    Toast.makeText(
                            AddressDeliveryActivity.this,
                            "Không tải được địa chỉ: " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<List<Address>> call,
                    Throwable t) {

                tvNoAddress.setVisibility(View.VISIBLE);
                tvNoAddress.setText("Lỗi kết nối: " + t.getMessage());

                Toast.makeText(
                        AddressDeliveryActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
