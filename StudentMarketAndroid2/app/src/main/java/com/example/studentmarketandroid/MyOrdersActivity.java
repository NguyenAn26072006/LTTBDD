
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;

import adapter.OrderAdapter;

public class MyOrdersActivity extends AppCompatActivity {

    RecyclerView rvMyOrders;
    RadioGroup rgOrderFilter;

    ApiService apiService;
    List<Order> orderList;
    OrderAdapter orderAdapter;

    private int buyerId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders);

        // Nút quay lại
        TextView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // Tiêu đề trang
        TextView tvScreenTitle = findViewById(R.id.tvScreenTitle);
        tvScreenTitle.setText("Đơn hàng của tôi");

        rvMyOrders = findViewById(R.id.rvMyOrders);
        rgOrderFilter = findViewById(R.id.rgOrderFilter);

        rvMyOrders.setLayoutManager(
                new LinearLayoutManager(this)
        );

        apiService = RetrofitClient.getApiService();

        buyerId = getSharedPreferences(
                "StudentMarket", MODE_PRIVATE
        ).getInt("userId", -1);

        if (buyerId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy tài khoản",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this,
                "Đang tải đơn hàng userId: " + buyerId,
                Toast.LENGTH_SHORT).show();

        loadOrders(buyerId);

        rgOrderFilter.setOnCheckedChangeListener(
                (group, checkedId) -> {
                    if (orderList != null) {
                        filterOrders(checkedId);
                    }
                }
        );
    }

    private void loadOrders(int buyerId) {

        apiService.getBuyerOrders(buyerId)
                .enqueue(new Callback<List<Order>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Order>> call,
                            @NonNull Response<List<Order>> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            orderList = response.body();

                            if (orderList.isEmpty()) {
                                Toast.makeText(
                                        MyOrdersActivity.this,
                                        "Bạn chưa có đơn hàng nào",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                            filterOrders(
                                    rgOrderFilter.getCheckedRadioButtonId()
                            );

                        } else {
                            Toast.makeText(
                                    MyOrdersActivity.this,
                                    "Không tải được đơn hàng",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Order>> call,
                            @NonNull Throwable t
                    ) {

                        Toast.makeText(
                                MyOrdersActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void filterOrders(int checkedId) {

        List<Order> filteredOrders = new ArrayList<>();

        for (Order order : orderList) {

            if (checkedId == R.id.rbAllOrders) {

                filteredOrders.add(order);

            } else if (checkedId == R.id.rbPendingOrders
                    && "PENDING".equals(order.orderStatus)) {

                filteredOrders.add(order);

            } else if (checkedId == R.id.rbShippingOrders
                    && (
                    "CONFIRMED".equals(order.orderStatus)
                            || "PREPARING".equals(order.orderStatus)
                            || "SHIPPING".equals(order.orderStatus)
                            || "READY_FOR_PICKUP".equals(order.orderStatus)
            )) {

                filteredOrders.add(order);

            } else if (checkedId == R.id.rbDeliveredOrders
                    && "COMPLETED".equals(order.orderStatus)) {

                filteredOrders.add(order);
            }
        }

        orderAdapter = new OrderAdapter(filteredOrders);
        rvMyOrders.setAdapter(orderAdapter);
    }
}
