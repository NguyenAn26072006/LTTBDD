
package com.example.studentmarketadmin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmarketadmin.adapter.AdminOrderAdapter;
import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminOrdersActivity extends AppCompatActivity {

    private EditText edtSearchOrder;
    private TextView tvAdminOrderSummary;
    private RadioGroup rgOrderFilter;
    private Spinner spOrderSort;
    private RecyclerView rvAdminOrders;

    private AdminOrderAdapter adapter;

    private final List<Map<String, Object>> allOrders =
            new ArrayList<>();

    private final List<Map<String, Object>> displayedOrders =
            new ArrayList<>();

    private String currentSearch = "";
    private String currentStatus = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_orders);

        initViews();
        setupRecyclerView();
        setupSearch();
        setupFilter();
        setupSort();

        loadOrders();
    }

    private void initViews() {
        edtSearchOrder = findViewById(R.id.edtSearchOrder);
        tvAdminOrderSummary = findViewById(R.id.tvAdminOrderSummary);
        rgOrderFilter = findViewById(R.id.rgOrderFilter);
        spOrderSort = findViewById(R.id.spOrderSort);
        rvAdminOrders = findViewById(R.id.rvAdminOrders);
    }

    private void setupRecyclerView() {
        adapter = new AdminOrderAdapter(displayedOrders);

        rvAdminOrders.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvAdminOrders.setAdapter(adapter);
    }

    // ================= TẢI ĐƠN HÀNG =================

    private void loadOrders() {
        RetrofitClient.getApiService()
                .getAdminOrders("", "")
                .enqueue(new Callback<List<Map<String, Object>>>() {

                    @Override
                    public void onResponse(
                            Call<List<Map<String, Object>>> call,
                            Response<List<Map<String, Object>>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            allOrders.clear();
                            allOrders.addAll(response.body());

                            applyFilters();

                        } else {
                            Toast.makeText(
                                    AdminOrdersActivity.this,
                                    "Không tải được danh sách đơn hàng",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Map<String, Object>>> call,
                            Throwable t) {

                        Toast.makeText(
                                AdminOrdersActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // ================= TÌM KIẾM =================

    private void setupSearch() {
        edtSearchOrder.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                currentSearch = s.toString().trim();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // ================= LỌC TRẠNG THÁI =================

    private void setupFilter() {
        rgOrderFilter.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    if (checkedId == R.id.rbOrderAll) {
                        currentStatus = "ALL";

                    } else if (checkedId == R.id.rbOrderPending) {
                        currentStatus = "PENDING";

                    } else if (checkedId == R.id.rbOrderShipping) {
                        currentStatus = "PROCESSING";

                    } else if (checkedId == R.id.rbOrderCompleted) {
                        currentStatus = "COMPLETED";

                    } else if (checkedId == R.id.rbOrderCancelled) {
                        currentStatus = "CANCELLED";
                    }

                    applyFilters();
                }
        );
    }

    // ================= SẮP XẾP =================

    private void setupSort() {
        spOrderSort.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id) {

                        applyFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );
    }

    // ================= ÁP DỤNG TÌM KIẾM + LỌC =================

    private void applyFilters() {
        displayedOrders.clear();

        for (Map<String, Object> order : allOrders) {

            String orderId = getText(order, "order_id");
            String buyerName = getText(order, "buyer_name");
            String status = getText(order, "order_status")
                    .toUpperCase(Locale.ROOT);

            String search = currentSearch.toLowerCase(Locale.ROOT);

            boolean matchesSearch =
                    search.isEmpty()
                            || orderId.toLowerCase(Locale.ROOT)
                            .contains(search)
                            || buyerName.toLowerCase(Locale.ROOT)
                            .contains(search);

            boolean matchesStatus = matchesStatus(status);

            if (matchesSearch && matchesStatus) {
                displayedOrders.add(order);
            }
        }

        sortOrders();

        adapter.notifyDataSetChanged();

        tvAdminOrderSummary.setText(
                "Danh sách đơn hàng (" + displayedOrders.size() + ")"
        );
    }

    // ================= KIỂM TRA TRẠNG THÁI =================

    private boolean matchesStatus(String status) {

        if (currentStatus.equals("ALL")) {
            return true;
        }

        if (currentStatus.equals("PROCESSING")) {
            return status.equals("CONFIRMED")
                    || status.equals("PREPARING")
                    || status.equals("SHIPPING")
                    || status.equals("READY_FOR_PICKUP");
        }

        return currentStatus.equals(status);
    }

    // ================= SẮP XẾP ĐƠN HÀNG =================

    private void sortOrders() {

        // API trả về đơn mới nhất trước.
        // Vị trí 0: Mới nhất.
        // Vị trí 1: Cũ nhất.

        if (spOrderSort.getSelectedItemPosition() == 1) {
            Collections.reverse(displayedOrders);
        }
    }

    // ================= LẤY DỮ LIỆU =================

    private String getText(
            Map<String, Object> data, String key) {

        Object value = data.get(key);

        return value == null
                ? ""
                : String.valueOf(value);
    }
}
