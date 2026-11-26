
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.RegisterRequest;
import com.example.studentmarketandroid.model.ApiResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private EditText edtRegisterName;
    private EditText edtRegisterEmail;
    private EditText edtRegisterPhone;
    private EditText edtRegisterPassword;
    private EditText edtRegisterConfirmPassword;

    private CheckBox cbRegisterTerms;

    private Button btnRegister;

    private TextView tvRegisterBack;
    private TextView tvGoLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        edtRegisterName = findViewById(R.id.edtRegisterName);
        edtRegisterEmail = findViewById(R.id.edtRegisterEmail);
        edtRegisterPhone = findViewById(R.id.edtRegisterPhone);
        edtRegisterPassword = findViewById(R.id.edtRegisterPassword);
        edtRegisterConfirmPassword = findViewById(R.id.edtRegisterConfirmPassword);

        cbRegisterTerms = findViewById(R.id.cbRegisterTerms);

        btnRegister = findViewById(R.id.btnRegister);

        tvRegisterBack = findViewById(R.id.tvRegisterBack);
        tvGoLogin = findViewById(R.id.tvGoLogin);

        tvRegisterBack.setOnClickListener(v -> finish());
        tvGoLogin.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> registerAccount());
    }

    private void registerAccount() {

        String name = edtRegisterName.getText().toString().trim();
        String email = edtRegisterEmail.getText().toString().trim();
        String phone = edtRegisterPhone.getText().toString().trim();
        String password = edtRegisterPassword.getText().toString();
        String confirmPassword = edtRegisterConfirmPassword.getText().toString();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            Toast.makeText(this,
                    "Vui lòng nhập đầy đủ thông tin",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtRegisterEmail.setError("Email không hợp lệ");
            return;
        }

        if (password.length() < 8) {
            edtRegisterPassword.setError("Mật khẩu phải có ít nhất 8 ký tự");
            return;
        }

        if (!password.equals(confirmPassword)) {
            edtRegisterConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return;
        }

        if (!cbRegisterTerms.isChecked()) {
            Toast.makeText(this,
                    "Bạn cần đồng ý với điều khoản sử dụng",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Tạo dữ liệu đăng ký
        RegisterRequest request = new RegisterRequest(
                name, email, phone, password
        );

        // Gửi dữ liệu đến Spring Boot
        btnRegister.setEnabled(false);

        RetrofitClient.getApiService()
                .registerAccount(request)
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response) {

                        btnRegister.setEnabled(true);

                        if (response.isSuccessful()
                                && response.body() != null) {

                            ApiResponse result = response.body();

                            Toast.makeText(RegisterActivity.this,
                                    result.message,
                                    Toast.LENGTH_LONG).show();

                            if (result.success) {
                                finish();
                            }

                        } else if (response.code() == 409) {

                            Toast.makeText(RegisterActivity.this,
                                    "Email đã được đăng ký",
                                    Toast.LENGTH_LONG).show();

                        } else {

                            Toast.makeText(RegisterActivity.this,
                                    "Đăng ký thất bại. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t) {

                        btnRegister.setEnabled(true);

                        Toast.makeText(RegisterActivity.this,
                                "Không thể kết nối máy chủ: "
                                        + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
