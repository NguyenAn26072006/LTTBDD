
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.ApiResponse;
import com.example.studentmarketandroid.model.ForgotPasswordRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText edtForgotEmail;
    private Button btnSendResetRequest;
    private TextView tvForgotBack, tvBackToLogin;

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        edtForgotEmail = findViewById(R.id.edtForgotEmail);
        btnSendResetRequest = findViewById(R.id.btnSendResetRequest);
        tvForgotBack = findViewById(R.id.tvForgotBack);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        apiService = RetrofitClient.getApiService();

        btnSendResetRequest.setOnClickListener(v -> sendOtp());

        tvForgotBack.setOnClickListener(v -> finish());
        tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void sendOtp() {

        String email = edtForgotEmail.getText().toString().trim();

        if (email.isEmpty()) {
            edtForgotEmail.setError("Vui lòng nhập email");
            edtForgotEmail.requestFocus();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            edtForgotEmail.setError("Email không hợp lệ");
            edtForgotEmail.requestFocus();
            return;
        }

        btnSendResetRequest.setEnabled(false);
        btnSendResetRequest.setText("Đang gửi...");

        ForgotPasswordRequest request =
                new ForgotPasswordRequest(email);

        apiService.sendForgotPasswordOtp(request)
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response) {

                        btnSendResetRequest.setEnabled(true);
                        btnSendResetRequest.setText("Gửi yêu cầu");

                        if (response.isSuccessful()
                                && response.body() != null) {

                            ApiResponse result = response.body();

                            if (result.success) {

                                // Lưu email để sử dụng ở màn hình tiếp theo
                                getSharedPreferences(
                                        "StudentMarket", MODE_PRIVATE)
                                        .edit()
                                        .putString("forgotPasswordEmail", email)
                                        .apply();

                                Toast.makeText(
                                        ForgotPasswordActivity.this,
                                        result.message != null
                                                ? result.message
                                                : "Đã gửi mã OTP",
                                        Toast.LENGTH_LONG
                                ).show();

                                // Chuyển sang màn hình nhập OTP
                                Intent intent = new Intent(
                                        ForgotPasswordActivity.this,
                                        ResetPasswordActivity.class
                                );

                                startActivity(intent);
                                finish();

                            } else {
                                Toast.makeText(
                                        ForgotPasswordActivity.this,
                                        result.message != null
                                                ? result.message
                                                : "Gửi OTP thất bại",
                                        Toast.LENGTH_LONG
                                ).show();
                            }

                        } else {
                            Toast.makeText(
                                    ForgotPasswordActivity.this,
                                    "Không thể gửi OTP. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t) {

                        btnSendResetRequest.setEnabled(true);
                        btnSendResetRequest.setText("Gửi yêu cầu");

                        Toast.makeText(
                                ForgotPasswordActivity.this,
                                "Không kết nối được máy chủ: "
                                        + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
