
package com.example.studentmarketadmin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminDashboardActivity extends AppCompatActivity {

    private TextView tvAdminTotalUsers;
    private TextView tvAdminTotalProducts;
    private TextView tvAdminPendingProducts;
    private TextView tvAdminTotalOrders;

    private Button btnManageUsers;
    private Button btnManageProducts;
    private Button btnManageOrders;
    private Button btnViewStatistics;
    private Button btnAdminLogout;

    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        userId = getIntent().getStringExtra("userId");

        tvAdminTotalUsers = findViewById(R.id.tvAdminTotalUsers);
        tvAdminTotalProducts = findViewById(R.id.tvAdminTotalProducts);
        tvAdminPendingProducts = findViewById(R.id.tvAdminPendingProducts);
        tvAdminTotalOrders = findViewById(R.id.tvAdminTotalOrders);

        btnManageUsers = findViewById(R.id.btnManageUsers);
        btnManageProducts = findViewById(R.id.btnManageProducts);
        btnManageOrders = findViewById(R.id.btnManageOrders);
        btnViewStatistics = findViewById(R.id.btnViewStatistics);
        btnAdminLogout = findViewById(R.id.btnAdminLogout);

        // Quản lý người dùng
        btnManageUsers.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminUsersActivity.class
            );
            intent.putExtra("adminUserId", userId);
            startActivity(intent);
        });

        // Quản lý sản phẩm
        btnManageProducts.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminProductsActivity.class
            );
            startActivity(intent);
        });

        // Quản lý đơn hàng
        btnManageOrders.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminOrdersActivity.class
            );
            startActivity(intent);
        });

        // Xem thống kê
        btnViewStatistics.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminStatisticsActivity.class
            );
            startActivity(intent);
        });

        // Đăng xuất
        btnAdminLogout.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminLoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private void loadDashboardData() {

        tvAdminTotalUsers.setText("...");
        tvAdminTotalProducts.setText("...");
        tvAdminPendingProducts.setText("...");
        tvAdminTotalOrders.setText("...");

        // Tổng số người dùng
        RetrofitClient.getApiService()
                .getUserSummary()
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Object total = response.body().get("total");

                            tvAdminTotalUsers.setText(
                                    total == null
                                            ? "0"
                                            : String.valueOf(total)
                            );

                        } else {
                            tvAdminTotalUsers.setText("--");
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        tvAdminTotalUsers.setText("--");
                    }
                });

        // Tổng số sản phẩm
        RetrofitClient.getApiService()
                .getProducts()
                .enqueue(new Callback<List<Map<String, Object>>>() {

                    @Override
                    public void onResponse(
                            Call<List<Map<String, Object>>> call,
                            Response<List<Map<String, Object>>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            List<Map<String, Object>> products =
                                    response.body();

                            tvAdminTotalProducts.setText(
                                    String.valueOf(products.size())
                            );

                            int pendingCount = 0;

                            for (Map<String, Object> product : products) {

                                Object status = product.get("status");

                                if (status != null
                                        && "PENDING".equalsIgnoreCase(
                                        String.valueOf(status))) {
                                    pendingCount++;
                                }
                            }

                            tvAdminPendingProducts.setText(
                                    String.valueOf(pendingCount)
                            );

                        } else {
                            tvAdminTotalProducts.setText("--");
                            tvAdminPendingProducts.setText("--");
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Map<String, Object>>> call,
                            Throwable t) {

                        tvAdminTotalProducts.setText("--");
                        tvAdminPendingProducts.setText("--");
                    }
                });

        // Tổng số đơn hàng
        RetrofitClient.getApiService()
                .getAdminOrders("", "")
                .enqueue(new Callback<List<Map<String, Object>>>() {

                    @Override
                    public void onResponse(
                            Call<List<Map<String, Object>>> call,
                            Response<List<Map<String, Object>>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            tvAdminTotalOrders.setText(
                                    String.valueOf(response.body().size())
                            );

                        } else {
                            tvAdminTotalOrders.setText("--");
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Map<String, Object>>> call,
                            Throwable t) {

                        tvAdminTotalOrders.setText("--");
                    }
                });
    }
}
