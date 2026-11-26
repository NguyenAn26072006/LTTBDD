
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.LoginRequest;
import com.example.studentmarketandroid.model.ApiResponse;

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

        // Đăng nhập bằng API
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

                btnLogin.setEnabled(true);
                btnLogin.setText("Đăng nhập");

                ApiResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {
                    // Lưu thông tin tài khoản đăng nhập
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

                } else if (result != null) {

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

            @Override
            public void onFailure(
                    Call<ApiResponse> call,
                    Throwable t) {

                btnLogin.setEnabled(true);
                btnLogin.setText("Đăng nhập");

                Toast.makeText(LoginActivity.this,
                        "Không thể kết nối máy chủ: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
