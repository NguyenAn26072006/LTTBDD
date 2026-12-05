
package com.example.studentmarketadmin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminLoginActivity extends AppCompatActivity {

    private EditText edtAdminEmail, edtAdminPassword;
    private Button btnAdminLogin;
    private TextView btnAdminBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        edtAdminEmail = findViewById(R.id.edtAdminEmail);
        edtAdminPassword = findViewById(R.id.edtAdminPassword);
        btnAdminLogin = findViewById(R.id.btnAdminLogin);
        btnAdminBack = findViewById(R.id.btnAdminBack);

        btnAdminBack.setOnClickListener(v -> finish());

        btnAdminLogin.setOnClickListener(v -> loginAdmin());
    }

    private void loginAdmin() {

        String email = edtAdminEmail.getText().toString().trim();
        String password = edtAdminPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Vui lòng nhập email và mật khẩu",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnAdminLogin.setEnabled(false);
        btnAdminLogin.setText("Đang đăng nhập...");

        Map<String, Object> request = new HashMap<>();
        request.put("email", email);
        request.put("password", password);

        RetrofitClient.getApiService()
                .loginAdmin(request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        btnAdminLogin.setEnabled(true);
                        btnAdminLogin.setText("Đăng nhập");

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    AdminLoginActivity.this,
                                    "Đăng nhập thất bại. Kiểm tra tài khoản hoặc mật khẩu.",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        Map<String, Object> data = response.body();

                        boolean success =
                                Boolean.TRUE.equals(data.get("success"));

                        if (!success) {
                            Toast.makeText(
                                    AdminLoginActivity.this,
                                    String.valueOf(data.get("message")),
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        String role = String.valueOf(data.get("role"));

                        if (!"ADMIN".equalsIgnoreCase(role)) {
                            Toast.makeText(
                                    AdminLoginActivity.this,
                                    "Tài khoản không có quyền quản trị!",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        Intent intent = new Intent(
                                AdminLoginActivity.this,
                                AdminDashboardActivity.class
                        );

                        intent.putExtra("userId",
                                String.valueOf(data.get("userId")));

                        intent.putExtra("fullName",
                                String.valueOf(data.get("fullName")));

                        intent.putExtra("email",
                                String.valueOf(data.get("email")));

                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        btnAdminLogin.setEnabled(true);
                        btnAdminLogin.setText("Đăng nhập");

                        Toast.makeText(
                                AdminLoginActivity.this,
                                "Không thể kết nối máy chủ: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
