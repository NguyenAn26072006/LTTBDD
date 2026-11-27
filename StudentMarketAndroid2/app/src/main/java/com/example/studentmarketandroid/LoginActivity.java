
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.LoginRequest;
import com.example.studentmarketandroid.model.ApiResponse;

import com.google.firebase.auth.FirebaseAuth;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText edtLoginEmail;
    private EditText edtLoginPassword;

    private Button btnLogin;
    private Button btnLoginGoogle;
    private Button btnLoginFacebook;

    private TextView tvForgotPassword;
    private TextView tvGoRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        edtLoginEmail = findViewById(R.id.edtLoginEmail);
        edtLoginPassword = findViewById(R.id.edtLoginPassword);

        btnLogin = findViewById(R.id.btnLogin);
        btnLoginGoogle = findViewById(R.id.btnLoginGoogle);
        btnLoginFacebook = findViewById(R.id.btnLoginFacebook);

        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvGoRegister = findViewById(R.id.tvGoRegister);

        // Chuyển sang màn hình đăng ký
        tvGoRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });

        // Chuyển sang màn hình quên mật khẩu
        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    ForgotPasswordActivity.class
            );
            startActivity(intent);
        });

        // Đăng nhập bằng API và Firebase
        btnLogin.setOnClickListener(v -> loginAccount());

        btnLoginGoogle.setOnClickListener(v ->
                Toast.makeText(this,
                        "Đăng nhập Google sẽ được tích hợp sau",
                        Toast.LENGTH_SHORT).show()
        );

        btnLoginFacebook.setOnClickListener(v ->
                Toast.makeText(this,
                        "Đăng nhập Facebook sẽ được tích hợp sau",
                        Toast.LENGTH_SHORT).show()
        );
    }

    // ================= ĐĂNG NHẬP =================

    private void loginAccount() {

        String email = edtLoginEmail.getText().toString().trim();
        String password = edtLoginPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Vui lòng nhập đầy đủ email và mật khẩu",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Đang đăng nhập...");

        LoginRequest request = new LoginRequest(email, password);

        Call<ApiResponse> call =
                RetrofitClient.getApiService().loginAccount(request);

        call.enqueue(new Callback<ApiResponse>() {

            @Override
            public void onResponse(
                    Call<ApiResponse> call,
                    Response<ApiResponse> response) {

                ApiResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    // Kiểm tra Firebase Custom Token
                    if (result.firebaseToken == null
                            || result.firebaseToken.trim().isEmpty()) {

                        resetLoginButton();

                        Toast.makeText(LoginActivity.this,
                                "Máy chủ chưa trả về Firebase Token.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Đăng nhập Firebase bằng Custom Token
                    btnLogin.setText("Đang xác thực Firebase...");

                    FirebaseAuth.getInstance()
                            .signInWithCustomToken(result.firebaseToken)
                            .addOnCompleteListener(LoginActivity.this, task -> {

                                if (task.isSuccessful()) {

                                    // Lấy Firebase ID Token
                                    FirebaseAuth.getInstance()
                                            .getCurrentUser()
                                            .getIdToken(true)
                                            .addOnSuccessListener(tokenResult -> {

                                                String idToken = tokenResult.getToken();

                                                if (idToken == null
                                                        || idToken.isEmpty()) {

                                                    resetLoginButton();

                                                    Toast.makeText(
                                                            LoginActivity.this,
                                                            "Không lấy được Firebase ID Token",
                                                            Toast.LENGTH_LONG
                                                    ).show();

                                                    return;
                                                }

                                                // Lưu Firebase ID Token để gọi API Chat
                                                SharedPreferences preferences =
                                                        getSharedPreferences(
                                                                "StudentMarket",
                                                                MODE_PRIVATE
                                                        );

                                                preferences.edit()
                                                        .putString(
                                                                "firebaseIdToken",
                                                                idToken
                                                        )
                                                        .apply();

                                                // Mở màn hình chính
                                                saveLoginAndOpenMain(result);
                                            })
                                            .addOnFailureListener(e -> {

                                                resetLoginButton();

                                                Toast.makeText(
                                                        LoginActivity.this,
                                                        "Không lấy được Firebase ID Token: "
                                                                + e.getMessage(),
                                                        Toast.LENGTH_LONG
                                                ).show();
                                            });

                                } else {

                                    resetLoginButton();

                                    String error = task.getException() != null
                                            ? task.getException().getMessage()
                                            : "Không xác định";

                                    Toast.makeText(
                                            LoginActivity.this,
                                            "Xác thực Firebase thất bại: " + error,
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });

                } else {

                    resetLoginButton();

                    if (result != null) {
                        Toast.makeText(LoginActivity.this,
                                result.message,
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(LoginActivity.this,
                                "Đăng nhập thất bại. Mã lỗi: "
                                        + response.code(),
                                Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(
                    Call<ApiResponse> call,
                    Throwable t) {

                resetLoginButton();

                Toast.makeText(LoginActivity.this,
                        "Không thể kết nối máy chủ: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // ================= LƯU TÀI KHOẢN =================

    private void saveLoginAndOpenMain(ApiResponse result) {

        SharedPreferences preferences =
                getSharedPreferences("StudentMarket", MODE_PRIVATE);

        preferences.edit()
                .putInt("userId", result.userId)
                .putString("fullName", result.fullName)
                .putString("email", result.email)
                .apply();

        Toast.makeText(LoginActivity.this,
                result.message,
                Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        intent.putExtra("userId", result.userId);
        intent.putExtra("fullName", result.fullName);
        intent.putExtra("email", result.email);

        startActivity(intent);
        finish();
    }

    // ================= KHÔI PHỤC NÚT =================

    private void resetLoginButton() {
        btnLogin.setEnabled(true);
        btnLogin.setText("Đăng nhập");
    }
}
