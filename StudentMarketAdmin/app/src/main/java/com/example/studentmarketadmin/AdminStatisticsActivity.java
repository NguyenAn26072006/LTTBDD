
package com.example.studentmarketadmin;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketadmin.api.AdminApiService;
import com.example.studentmarketadmin.api.RetrofitClient;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminStatisticsActivity extends AppCompatActivity {

    private TextView tvStatsUsers, tvStatsProducts, tvStatsSold;
    private TextView tvStatsOrders, tvStatsRevenue;
    private TextView tvStatsPending, tvStatsProcessing;
    private TextView tvStatsCompleted, tvStatsCancelled;

    private AdminApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_statistics);

        apiService = RetrofitClient.getApiService();

        initViews();
        loadUsers();
        loadProducts();
        loadOrders();
    }

    private void initViews() {
        tvStatsUsers = findViewById(R.id.tvStatsUsers);
        tvStatsProducts = findViewById(R.id.tvStatsProducts);
        tvStatsSold = findViewById(R.id.tvStatsSold);

        tvStatsOrders = findViewById(R.id.tvStatsOrders);
        tvStatsRevenue = findViewById(R.id.tvStatsRevenue);

        tvStatsPending = findViewById(R.id.tvStatsPending);
        tvStatsProcessing = findViewById(R.id.tvStatsProcessing);
        tvStatsCompleted = findViewById(R.id.tvStatsCompleted);
        tvStatsCancelled = findViewById(R.id.tvStatsCancelled);
    }

    private void loadUsers() {
        apiService.getUserSummary().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call,
                                   Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Object total = response.body().get("total");
                    tvStatsUsers.setText(total == null ? "0" : String.valueOf(total));
                } else {
                    tvStatsUsers.setText("--");
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                tvStatsUsers.setText("--");
            }
        });
    }

    private void loadProducts() {
        apiService.getAdminProducts().enqueue(new Callback<List<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<List<Map<String, Object>>> call,
                                   Response<List<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Map<String, Object>> products = response.body();

                    int soldCount = 0;

                    for (Map<String, Object> product : products) {
                        String status = getText(product, "status");

                        if ("SOLD".equalsIgnoreCase(status)) {
                            soldCount++;
                        }
                    }

                    tvStatsProducts.setText(String.valueOf(products.size()));
                    tvStatsSold.setText(String.valueOf(soldCount));
                } else {
                    tvStatsProducts.setText("--");
                    tvStatsSold.setText("--");
                }
            }

            @Override
            public void onFailure(Call<List<Map<String, Object>>> call, Throwable t) {
                tvStatsProducts.setText("--");
                tvStatsSold.setText("--");
            }
        });
    }

    private void loadOrders() {
        apiService.getAdminOrders("", "").enqueue(new Callback<List<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<List<Map<String, Object>>> call,
                                   Response<List<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Map<String, Object>> orders = response.body();

                    int pending = 0;
                    int processing = 0;
                    int completed = 0;
                    int cancelled = 0;
                    double revenue = 0;

                    for (Map<String, Object> order : orders) {
                        String status = getText(order, "order_status");

                        if ("PENDING".equalsIgnoreCase(status)) {
                            pending++;
                        } else if (
                                "CONFIRMED".equalsIgnoreCase(status)
                                        || "PREPARING".equalsIgnoreCase(status)
                                        || "SHIPPING".equalsIgnoreCase(status)
                                        || "READY_FOR_PICKUP".equalsIgnoreCase(status)
                        ) {
                            processing++;
                        } else if ("COMPLETED".equalsIgnoreCase(status)) {
                            completed++;
                            revenue += getDouble(order, "total_amount");
                        } else if ("CANCELLED".equalsIgnoreCase(status)) {
                            cancelled++;
                        }
                    }

                    tvStatsOrders.setText(String.valueOf(orders.size()));
                    tvStatsPending.setText(String.valueOf(pending));
                    tvStatsProcessing.setText(String.valueOf(processing));
                    tvStatsCompleted.setText(String.valueOf(completed));
                    tvStatsCancelled.setText(String.valueOf(cancelled));
                    tvStatsRevenue.setText(formatCurrency(revenue));
                } else {
                    showOrderError();
                }
            }

            @Override
            public void onFailure(Call<List<Map<String, Object>>> call, Throwable t) {
                showOrderError();
            }
        });
    }

    private String getText(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private double getDouble(Map<String, Object> data, String key) {
        Object value = data.get(key);

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private String formatCurrency(double amount) {
        NumberFormat formatter = NumberFormat.getInstance(new Locale("vi", "VN"));
        return formatter.format(amount) + " đ";
    }

    private void showOrderError() {
        tvStatsOrders.setText("--");
        tvStatsPending.setText("--");
        tvStatsProcessing.setText("--");
        tvStatsCompleted.setText("--");
        tvStatsCancelled.setText("--");
        tvStatsRevenue.setText("--");
    }
}
