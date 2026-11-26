
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText edtForgotEmail;
    private Button btnSendResetRequest;
    private TextView tvForgotBack, tvBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        edtForgotEmail = findViewById(R.id.edtForgotEmail);
        btnSendResetRequest = findViewById(R.id.btnSendResetRequest);
        tvForgotBack = findViewById(R.id.tvForgotBack);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        btnSendResetRequest.setOnClickListener(v -> {
            String email = edtForgotEmail.getText().toString().trim();

            if (email.isEmpty()) {
                edtForgotEmail.setError("Vui lòng nhập email");
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                edtForgotEmail.setError("Email không hợp lệ");
                return;
            }

            Toast.makeText(this,
                    "Email hợp lệ. Sẽ kết nối chức năng gửi OTP.",
                    Toast.LENGTH_SHORT).show();
        });

        tvForgotBack.setOnClickListener(v -> finish());
        tvBackToLogin.setOnClickListener(v -> finish());
    }
}
