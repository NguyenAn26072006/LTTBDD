
package com.example.studentmarketadmin;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminUserDetailActivity extends AppCompatActivity {

    private TextView tvName, tvEmail, tvStatus;
    private TextView tvPhone, tvJoined, tvRole;

    private Button btnEdit, btnLock;

    private Map<String, Object> user;

    private String adminUserId;
    private int targetUserId;

    private static final int REQUEST_EDIT_USER = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_user_detail);

        tvName = findViewById(R.id.tvDetailUserName);
        tvEmail = findViewById(R.id.tvDetailUserEmail);
        tvStatus = findViewById(R.id.tvDetailUserStatus);
        tvPhone = findViewById(R.id.tvDetailPhone);
        tvJoined = findViewById(R.id.tvDetailJoined);
        tvRole = findViewById(R.id.tvDetailRole);

        btnEdit = findViewById(R.id.btnEditUserDetail);
        btnLock = findViewById(R.id.btnLockUserDetail);

        findViewById(R.id.btnBackUserDetail)
                .setOnClickListener(v -> finish());

        adminUserId = getIntent().getStringExtra("adminUserId");

        if (adminUserId == null) {
            adminUserId = "";
        }

        Object userObject = getIntent().getSerializableExtra("user");

        if (!(userObject instanceof Map)) {

            Toast.makeText(
                    this,
                    "Không tìm thấy thông tin người dùng",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        user = new HashMap<>((Map<String, Object>) userObject);

        try {
            targetUserId = (int) Double.parseDouble(getValue("id"));

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "ID người dùng không hợp lệ",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        displayUser();

        btnEdit.setOnClickListener(v -> openEditUser());

        btnLock.setOnClickListener(v -> confirmUpdateStatus());
    }

    // =========================
    // HIỂN THỊ THÔNG TIN
    // =========================
    private void displayUser() {

        tvName.setText(getValue("full_name"));
        tvEmail.setText(getValue("email"));

        String phone = getValue("phone");

        tvPhone.setText(
                phone.isEmpty() ? "Chưa cập nhật" : phone
        );

        String joined = getValue("created_at");

        tvJoined.setText(
                joined.isEmpty() ? "Chưa có thông tin" : joined
        );

        String role = getValue("role");

        tvRole.setText(
                "ADMIN".equalsIgnoreCase(role)
                        ? "Quản trị viên"
                        : "Người dùng"
        );

        String status = getValue("account_status");

        if ("LOCKED".equalsIgnoreCase(status)) {

            tvStatus.setText("● Tài khoản đã khóa");
            tvStatus.setTextColor(getColor(R.color.admin_red));

            btnLock.setText("Mở khóa tài khoản");

        } else if ("PENDING".equalsIgnoreCase(status)) {

            tvStatus.setText("● Tài khoản chờ duyệt");
            tvStatus.setTextColor(getColor(R.color.admin_orange));

            btnLock.setText("Khóa tài khoản");

        } else {

            tvStatus.setText("● Tài khoản hoạt động");
            tvStatus.setTextColor(getColor(R.color.admin_green));

            btnLock.setText("Khóa tài khoản");
        }

        btnLock.setEnabled(true);

        boolean isSelf = adminUserId.equals(getValue("id"));

        if (isSelf) {
            btnLock.setText("Tài khoản của bạn");
            btnLock.setEnabled(false);
            btnEdit.setEnabled(true);
        }
    }

    // =========================
    // MỞ MÀN HÌNH CHỈNH SỬA
    // =========================
    private void openEditUser() {

        Intent intent = new Intent(
                AdminUserDetailActivity.this,
                AdminEditUserActivity.class
        );

        intent.putExtra("user", new HashMap<>(user));
        intent.putExtra("adminUserId", adminUserId);

        startActivityForResult(intent, REQUEST_EDIT_USER);
    }

    // =========================
    // NHẬN DỮ LIỆU SAU CHỈNH SỬA
    // =========================
    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_EDIT_USER
                && resultCode == RESULT_OK
                && data != null) {

            Object updatedUser = data.getSerializableExtra("user");

            if (updatedUser instanceof Map) {

                user = new HashMap<>(
                        (Map<String, Object>) updatedUser
                );

                displayUser();

                setResult(RESULT_OK);

                Toast.makeText(
                        this,
                        "Đã cập nhật thông tin người dùng",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    // =========================
    // XÁC NHẬN KHÓA / MỞ KHÓA
    // =========================
    private void confirmUpdateStatus() {

        boolean isLocked =
                "LOCKED".equalsIgnoreCase(
                        getValue("account_status")
                );

        String title = isLocked
                ? "Xác nhận mở khóa"
                : "Xác nhận khóa tài khoản";

        String message = isLocked
                ? "Bạn có chắc chắn muốn mở khóa tài khoản này?"
                : "Bạn có chắc chắn muốn khóa tài khoản này?";

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Hủy", (dialog, which) ->
                        dialog.dismiss())
                .setPositiveButton(
                        isLocked ? "Mở khóa" : "Khóa",
                        (dialog, which) -> updateAccountStatus()
                )
                .show();
    }

    // =========================
    // CẬP NHẬT TRẠNG THÁI
    // =========================
    private void updateAccountStatus() {

        boolean isLocked =
                "LOCKED".equalsIgnoreCase(
                        getValue("account_status")
                );

        String newStatus = isLocked ? "ACTIVE" : "LOCKED";

        Map<String, String> request = new HashMap<>();
        request.put("account_status", newStatus);

        btnLock.setEnabled(false);
        btnLock.setText("Đang cập nhật...");

        RetrofitClient.getApiService()
                .updateUserStatus(targetUserId, request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()) {

                            user.put("account_status", newStatus);

                            displayUser();

                            setResult(RESULT_OK);

                            Toast.makeText(
                                    AdminUserDetailActivity.this,
                                    isLocked
                                            ? "Đã mở khóa tài khoản"
                                            : "Đã khóa tài khoản",
                                    Toast.LENGTH_SHORT
                            ).show();

                        } else {

                            displayUser();

                            Toast.makeText(
                                    AdminUserDetailActivity.this,
                                    "Không thể cập nhật trạng thái. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        displayUser();

                        Toast.makeText(
                                AdminUserDetailActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // =========================
    // LẤY DỮ LIỆU
    // =========================
    private String getValue(String key) {

        Object value = user.get(key);

        return value == null
                ? ""
                : String.valueOf(value);
    }
}
