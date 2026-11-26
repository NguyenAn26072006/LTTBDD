
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import  adapter.CheckoutAdapter;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;
import android.content.Intent;
import java.text.DecimalFormat;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CheckoutActivity extends AppCompatActivity {

    private TextView tvCheckoutCount;
    private TextView tvCheckoutSubtotal;
    private TextView tvCheckoutShipping;
    private TextView tvCheckoutTotal;
    private RecyclerView rvCheckoutItems;
    private Button btnCheckout;

    private int productId;
    private Product currentProduct;

    private double shippingFee = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        tvCheckoutCount = findViewById(R.id.tvCheckoutCount);
        tvCheckoutSubtotal = findViewById(R.id.tvCheckoutSubtotal);
        tvCheckoutShipping = findViewById(R.id.tvCheckoutShipping);
        tvCheckoutTotal = findViewById(R.id.tvCheckoutTotal);
        rvCheckoutItems = findViewById(R.id.rvCheckoutItems);
        btnCheckout = findViewById(R.id.btnCheckout);

        rvCheckoutItems.setLayoutManager(
                new LinearLayoutManager(this)
        );

        productId = getIntent().getIntExtra("product_id", -1);

        if (productId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy sản phẩm",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnCheckout.setEnabled(false);

        loadProduct();

        btnCheckout.setOnClickListener(v -> {
            if (currentProduct != null) {
                Intent intent = new Intent(
                        CheckoutActivity.this,
                        AddressDeliveryActivity.class
                );

                intent.putExtra("product_id", productId);
                startActivity(intent);
            }
        });
    }

    private void loadProduct() {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getProductById(productId).enqueue(
                new Callback<Product>() {

                    @Override
                    public void onResponse(
                            Call<Product> call,
                            Response<Product> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            currentProduct = response.body();

                            displayProduct();

                        } else {
                            Toast.makeText(CheckoutActivity.this,
                                    "Không lấy được sản phẩm",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Product> call,
                            Throwable t) {

                        Toast.makeText(CheckoutActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void displayProduct() {
        rvCheckoutItems.setAdapter(new CheckoutAdapter(currentProduct));
        DecimalFormat formatter = new DecimalFormat("#,###");

        tvCheckoutCount.setText("Sản phẩm đang mua: 1");

        tvCheckoutSubtotal.setText(
                "Tạm tính: " + formatter.format(currentProduct.price) + "đ"
        );

        tvCheckoutShipping.setText(
                "Phí vận chuyển: " + formatter.format(shippingFee) + "đ"
        );

        double total = currentProduct.price + shippingFee;

        tvCheckoutTotal.setText(
                "Tổng thanh toán: " + formatter.format(total) + "đ"
        );

        btnCheckout.setEnabled(true);
    }
}
