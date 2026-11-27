
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.ApiResponse;
import com.example.studentmarketandroid.model.ForgotPasswordRequest;
import com.example.studentmarketandroid.model.ResetPasswordRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ResetPasswordActivity extends AppCompatActivity {

    private TextView tvResetEmail, tvResetBack, tvResendOtp;
    private EditText edtResetOtp, edtResetNewPassword;
    private EditText edtResetConfirmPassword;
    private Button btnResetPassword;

    private String email;
    private ApiService apiService;
    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        tvResetEmail = findViewById(R.id.tvResetEmail);
        tvResetBack = findViewById(R.id.tvResetBack);
        tvResendOtp = findViewById(R.id.tvResendOtp);

        edtResetOtp = findViewById(R.id.edtResetOtp);
        edtResetNewPassword =
                findViewById(R.id.edtResetNewPassword);
        edtResetConfirmPassword =
                findViewById(R.id.edtResetConfirmPassword);

        btnResetPassword = findViewById(R.id.btnResetPassword);

        SharedPreferences preferences =
                getSharedPreferences("StudentMarket", MODE_PRIVATE);

        email = preferences.getString("forgotPasswordEmail", "");

        tvResetEmail.setText(email);

        apiService = RetrofitClient.getApiService();

        tvResetBack.setOnClickListener(v -> finish());

        btnResetPassword.setOnClickListener(v -> resetPassword());

        tvResendOtp.setOnClickListener(v -> resendOtp());

        // OTP vừa được gửi ở màn hình trước,
        // bắt đầu thời gian chờ 60 giây.
        startResendCountdown();
    }

    // Đếm ngược 60 giây trước khi được gửi lại OTP
    private void startResendCountdown() {

        if (resendTimer != null) {
            resendTimer.cancel();
        }

        tvResendOtp.setEnabled(false);

        resendTimer = new CountDownTimer(60000, 1000) {

            @Override
            public void onTick(long millisUntilFinished) {

                int seconds =
                        (int) (millisUntilFinished / 1000);

                tvResendOtp.setText(
                        "Gửi lại OTP sau " + seconds + " giây"
                );
            }

            @Override
            public void onFinish() {

                tvResendOtp.setEnabled(true);
                tvResendOtp.setText(
                        "Chưa nhận được mã? Gửi lại OTP"
                );
            }
        }.start();
    }

    // Gửi lại OTP
    private void resendOtp() {

        if (email == null || email.isEmpty()) {
            Toast.makeText(this,
                    "Không tìm thấy email",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        tvResendOtp.setEnabled(false);
        tvResendOtp.setText("Đang gửi OTP...");

        ForgotPasswordRequest request =
                new ForgotPasswordRequest(email);

        apiService.sendForgotPasswordOtp(request)
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response) {

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().success) {

                            Toast.makeText(
                                    ResetPasswordActivity.this,
                                    response.body().message != null
                                            ? response.body().message
                                            : "Đã gửi lại mã OTP",
                                    Toast.LENGTH_LONG
                            ).show();

                            // Xóa OTP cũ để nhập mã mới
                            edtResetOtp.setText("");

                            // Bắt đầu lại 60 giây
                            startResendCountdown();

                        } else {

                            String message =
                                    "Không thể gửi lại OTP. Vui lòng thử lại.";

                            if (response.body() != null
                                    && response.body().message != null) {
                                message = response.body().message;
                            }

                            Toast.makeText(
                                    ResetPasswordActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            if (response.code() == 429) {
                                startResendCountdown();
                            } else {
                                tvResendOtp.setEnabled(true);
                                tvResendOtp.setText(
                                        "Chưa nhận được mã? Gửi lại OTP"
                                );
                            }
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t) {

                        tvResendOtp.setEnabled(true);
                        tvResendOtp.setText(
                                "Chưa nhận được mã? Gửi lại OTP"
                        );

                        Toast.makeText(
                                ResetPasswordActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Xác nhận đổi mật khẩu
    private void resetPassword() {

        String otp = edtResetOtp.getText().toString().trim();

        String newPassword =
                edtResetNewPassword.getText().toString().trim();

        String confirmPassword =
                edtResetConfirmPassword.getText().toString().trim();

        if (email == null || email.isEmpty()) {
            Toast.makeText(this,
                    "Không tìm thấy email. Vui lòng thực hiện lại.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (otp.isEmpty()) {
            edtResetOtp.setError("Vui lòng nhập mã OTP");
            edtResetOtp.requestFocus();
            return;
        }

        if (newPassword.isEmpty()) {
            edtResetNewPassword.setError(
                    "Vui lòng nhập mật khẩu mới");
            edtResetNewPassword.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            edtResetConfirmPassword.setError(
                    "Vui lòng xác nhận mật khẩu");
            edtResetConfirmPassword.requestFocus();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            edtResetConfirmPassword.setError(
                    "Mật khẩu xác nhận không khớp");
            edtResetConfirmPassword.requestFocus();
            return;
        }

        btnResetPassword.setEnabled(false);
        btnResetPassword.setText("Đang xử lý...");

        ResetPasswordRequest request =
                new ResetPasswordRequest(
                        email,
                        otp,
                        newPassword
                );

        apiService.resetPassword(request)
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response) {

                        btnResetPassword.setEnabled(true);
                        btnResetPassword.setText(
                                "Xác nhận đổi mật khẩu");

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().success) {

                            Toast.makeText(
                                    ResetPasswordActivity.this,
                                    "Đổi mật khẩu thành công!",
                                    Toast.LENGTH_LONG
                            ).show();

                            getSharedPreferences(
                                    "StudentMarket", MODE_PRIVATE)
                                    .edit()
                                    .remove("forgotPasswordEmail")
                                    .apply();

                            Intent intent = new Intent(
                                    ResetPasswordActivity.this,
                                    LoginActivity.class
                            );

                            intent.setFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
                            );

                            startActivity(intent);
                            finish();

                        } else {

                            String message =
                                    "OTP không đúng hoặc đã hết hạn";

                            if (response.body() != null
                                    && response.body().message != null) {
                                message = response.body().message;
                            }

                            Toast.makeText(
                                    ResetPasswordActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t) {

                        btnResetPassword.setEnabled(true);
                        btnResetPassword.setText(
                                "Xác nhận đổi mật khẩu");

                        Toast.makeText(
                                ResetPasswordActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (resendTimer != null) {
            resendTimer.cancel();
        }
    }
}
