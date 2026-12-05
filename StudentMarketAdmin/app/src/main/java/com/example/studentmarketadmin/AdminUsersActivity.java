
package com.example.studentmarketadmin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmarketadmin.adapter.AdminUserAdapter;
import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminUsersActivity extends AppCompatActivity {

    private EditText edtSearchUser;
    private TextView tvUserSummary;
    private RecyclerView rvAdminUsers;
    private RadioGroup rgUserFilter;

    private AdminUserAdapter adapter;

    private final List<Map<String, Object>> allUserList =
            new ArrayList<>();

    private final List<Map<String, Object>> userList =
            new ArrayList<>();

    private String currentSearch = "";
    private String currentStatus = "ALL";
    private String adminUserId;

    private boolean firstResume = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_users);

        adminUserId = getIntent().getStringExtra("adminUserId");

        edtSearchUser = findViewById(R.id.edtSearchUser);
        tvUserSummary = findViewById(R.id.tvUserSummary);
        rvAdminUsers = findViewById(R.id.rvAdminUsers);
        rgUserFilter = findViewById(R.id.rgUserFilter);

        rvAdminUsers.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new AdminUserAdapter(
                userList,
                adminUserId,
                this::refreshAfterUserChanged
        );

        rvAdminUsers.setAdapter(adapter);

        setupSearch();
        setupFilter();

        loadUsers();
        loadUserSummary();
    }

    // Tải lại khi quay về từ màn hình chi tiết/chỉnh sửa
    @Override
    protected void onResume() {
        super.onResume();

        if (firstResume) {
            firstResume = false;
            return;
        }

        loadUsers();
        loadUserSummary();
    }

    // TÌM KIẾM
    private void setupSearch() {

        edtSearchUser.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                currentSearch = s.toString().trim();
                filterUsers();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // LỌC TRẠNG THÁI
    private void setupFilter() {

        rgUserFilter.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    if (checkedId == R.id.rbUserAll) {
                        currentStatus = "ALL";

                    } else if (checkedId == R.id.rbUserActive) {
                        currentStatus = "ACTIVE";

                    } else if (checkedId == R.id.rbUserPending) {
                        currentStatus = "PENDING";

                    } else if (checkedId == R.id.rbUserLocked) {
                        currentStatus = "LOCKED";
                    }

                    filterUsers();
                }
        );
    }

    // TẢI DANH SÁCH NGƯỜI DÙNG
    private void loadUsers() {

        RetrofitClient.getApiService()
                .getAdminUsers("")
                .enqueue(new Callback<List<Map<String, Object>>>() {

                    @Override
                    public void onResponse(
                            Call<List<Map<String, Object>>> call,
                            Response<List<Map<String, Object>>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            allUserList.clear();
                            allUserList.addAll(response.body());

                            filterUsers();

                        } else {

                            Toast.makeText(
                                    AdminUsersActivity.this,
                                    "Không tải được danh sách người dùng",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Map<String, Object>>> call,
                            Throwable t) {

                        Toast.makeText(
                                AdminUsersActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // TẢI THỐNG KÊ
    private void loadUserSummary() {

        tvUserSummary.setText("Đang tải thống kê...");

        RetrofitClient.getApiService()
                .getUserSummary()
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Map<String, Object> data = response.body();

                            String summary =
                                    "Tổng: " + getNumber(data, "total")
                                            + " tài khoản · Hoạt động: "
                                            + getNumber(data, "active")
                                            + " · Chờ duyệt: "
                                            + getNumber(data, "pending")
                                            + " · Đã khóa: "
                                            + getNumber(data, "locked");

                            tvUserSummary.setText(summary);

                        } else {

                            tvUserSummary.setText(
                                    "Không tải được thống kê"
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        tvUserSummary.setText(
                                "Lỗi kết nối thống kê"
                        );
                    }
                });
    }

    // TÌM KIẾM KẾT HỢP LỌC
    private void filterUsers() {

        userList.clear();

        for (Map<String, Object> user : allUserList) {

            String status = getValue(user, "account_status");

            if (status.isEmpty()) {
                status = "ACTIVE";
            }

            String name = getValue(user, "full_name");
            String email = getValue(user, "email");
            String phone = getValue(user, "phone");

            boolean matchesSearch =
                    name.toLowerCase().contains(
                            currentSearch.toLowerCase()
                    )
                            || email.toLowerCase().contains(
                            currentSearch.toLowerCase()
                    )
                            || phone.toLowerCase().contains(
                            currentSearch.toLowerCase()
                    );

            boolean matchesStatus =
                    currentStatus.equals("ALL")
                            || currentStatus.equalsIgnoreCase(status);

            if (matchesSearch && matchesStatus) {
                userList.add(user);
            }
        }

        adapter.notifyDataSetChanged();
    }

    // CẬP NHẬT SAU KHI KHÓA / MỞ KHÓA
    private void refreshAfterUserChanged() {

        filterUsers();
        loadUserSummary();
    }

    // LẤY GIÁ TRỊ TỪ API
    private String getValue(
            Map<String, Object> data,
            String key) {

        Object value = data.get(key);

        return value == null
                ? ""
                : String.valueOf(value);
    }

    private String getNumber(
            Map<String, Object> data,
            String key) {

        Object value = data.get(key);

        return value == null
                ? "0"
                : String.valueOf(value);
    }

    public String getAdminUserId() {
        return adminUserId;
    }
}
