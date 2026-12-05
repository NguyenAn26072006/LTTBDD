
package com.example.studentmarketadmin;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminEditUserActivity extends AppCompatActivity {

    private EditText edtName;
    private EditText edtEmail;
    private EditText edtPhone;

    private Spinner spRole;

    private RadioGroup rgStatus;
    private RadioButton rbActive;
    private RadioButton rbLocked;

    private Button btnSave;

    private Map<String, Object> user;

    private int userId;
    private String adminUserId;

    private String originalRole;
    private String originalStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_edit_user);

        // ÁNH XẠ GIAO DIỆN
        edtName = findViewById(R.id.edtEditUserName);
        edtEmail = findViewById(R.id.edtEditUserEmail);
        edtPhone = findViewById(R.id.edtEditUserPhone);

        spRole = findViewById(R.id.spEditUserRole);

        rgStatus = findViewById(R.id.rgEditUserStatus);
        rbActive = findViewById(R.id.rbEditUserActive);
        rbLocked = findViewById(R.id.rbEditUserLocked);

        btnSave = findViewById(R.id.btnSaveUserChanges);

        findViewById(R.id.btnBackEditUser)
                .setOnClickListener(v -> finish());

        // NHẬN THÔNG TIN TỪ MÀN HÌNH TRƯỚC
        adminUserId = getIntent().getStringExtra("adminUserId");

        if (adminUserId == null) {
            adminUserId = "";
        }

        Object data = getIntent().getSerializableExtra("user");

        if (!(data instanceof Map)) {

            Toast.makeText(
                    this,
                    "Không tìm thấy thông tin người dùng",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        user = new HashMap<>((Map<String, Object>) data);

        try {
            userId = (int) Double.parseDouble(
                    String.valueOf(user.get("id"))
            );

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "ID người dùng không hợp lệ",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        originalRole = getValue("role");
        originalStatus = getValue("account_status");

        setupRoleSpinner();
        displayUser();

        btnSave.setOnClickListener(v -> saveUser());
    }

    // =========================
    // SPINNER VAI TRÒ
    // =========================
    private void setupRoleSpinner() {

        String[] roles = {
                "Người dùng",
                "Quản trị viên"
        };

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        roles
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spRole.setAdapter(adapter);
    }

    // =========================
    // HIỂN THỊ THÔNG TIN
    // =========================
    private void displayUser() {

        edtName.setText(getValue("full_name"));
        edtEmail.setText(getValue("email"));
        edtPhone.setText(getValue("phone"));

        if ("ADMIN".equalsIgnoreCase(originalRole)) {
            spRole.setSelection(1);
        } else {
            spRole.setSelection(0);
        }

        if ("LOCKED".equalsIgnoreCase(originalStatus)) {
            rbLocked.setChecked(true);
        } else {
            rbActive.setChecked(true);
        }

        // Không cho tự thay đổi quyền hoặc trạng thái của chính mình
        boolean isSelf = adminUserId.equals(getValue("id"));

        spRole.setEnabled(!isSelf);
        rbActive.setEnabled(!isSelf);
        rbLocked.setEnabled(!isSelf);
    }

    // =========================
    // LƯU THAY ĐỔI
    // =========================
    private void saveUser() {

        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();

        // KIỂM TRA HỌ TÊN
        if (name.isEmpty()) {

            edtName.setError("Vui lòng nhập họ tên");
            edtName.requestFocus();
            return;
        }

        // KIỂM TRA EMAIL
        if (email.isEmpty()) {

            edtEmail.setError("Vui lòng nhập email");
            edtEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            edtEmail.setError("Email không hợp lệ");
            edtEmail.requestFocus();
            return;
        }

        // KIỂM TRA SỐ ĐIỆN THOẠI
        if (!phone.isEmpty()
                && !phone.matches("[0-9+ ]{9,15}")) {

            edtPhone.setError("Số điện thoại không hợp lệ");
            edtPhone.requestFocus();
            return;
        }

        String newRole = spRole.getSelectedItemPosition() == 1
                ? "ADMIN"
                : "USER";

        String newStatus = rbLocked.isChecked()
                ? "LOCKED"
                : "ACTIVE";

        boolean isSelf = adminUserId.equals(getValue("id"));

        if (isSelf
                && (!newRole.equalsIgnoreCase(originalRole)
                || !newStatus.equalsIgnoreCase(originalStatus))) {

            Toast.makeText(
                    this,
                    "Không thể tự thay đổi quyền hoặc trạng thái tài khoản",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // DỮ LIỆU CẬP NHẬT
        Map<String, String> request = new HashMap<>();

        request.put("full_name", name);
        request.put("email", email);
        request.put("phone", phone);
        request.put("role", newRole);

        btnSave.setEnabled(false);
        btnSave.setText("Đang lưu...");

        // GỌI API CẬP NHẬT THÔNG TIN
        RetrofitClient.getApiService()
                .updateAdminUser(userId, request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()) {

                            // Lưu dữ liệu mới vào đối tượng hiện tại
                            user.put("full_name", name);
                            user.put("email", email);
                            user.put("phone", phone);
                            user.put("role", newRole);

                            // Chỉ gọi API đổi trạng thái nếu có thay đổi
                            if (!newStatus.equalsIgnoreCase(originalStatus)) {

                                updateStatus(newStatus);

                            } else {

                                finishSuccessfully();
                            }

                        } else {

                            restoreButton();

                            Toast.makeText(
                                    AdminEditUserActivity.this,
                                    "Không thể lưu thông tin. Mã lỗi: "
                                            + response.code()
                                            + ". Email có thể đã được sử dụng.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        restoreButton();

                        Toast.makeText(
                                AdminEditUserActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // =========================
    // CẬP NHẬT TRẠNG THÁI
    // =========================
    private void updateStatus(String status) {

        Map<String, String> request = new HashMap<>();

        request.put("account_status", status);

        RetrofitClient.getApiService()
                .updateUserStatus(userId, request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()) {

                            user.put("account_status", status);
                            originalStatus = status;

                            finishSuccessfully();

                        } else {

                            restoreButton();

                            Toast.makeText(
                                    AdminEditUserActivity.this,
                                    "Thông tin cá nhân đã lưu nhưng trạng thái chưa cập nhật. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        restoreButton();

                        Toast.makeText(
                                AdminEditUserActivity.this,
                                "Thông tin cá nhân đã lưu nhưng lỗi cập nhật trạng thái: "
                                        + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // =========================
    // TRẢ DỮ LIỆU VỀ MÀN HÌNH CHI TIẾT
    // =========================
    private void finishSuccessfully() {

        android.content.Intent resultIntent =
                new android.content.Intent();

        resultIntent.putExtra("user", new HashMap<>(user));

        setResult(RESULT_OK, resultIntent);

        Toast.makeText(
                this,
                "Cập nhật người dùng thành công",
                Toast.LENGTH_SHORT
        ).show();

        finish();
    }

    // =========================
    // KHÔI PHỤC NÚT LƯU
    // =========================
    private void restoreButton() {

        btnSave.setEnabled(true);
        btnSave.setText("Lưu thay đổi");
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
