
package com.example.studentmarketandroid;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Profile;
import com.example.studentmarketandroid.model.UpdateProfileRequest;
import com.example.studentmarketandroid.model.ApiResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditProfileActivity extends AppCompatActivity {

    private EditText edtName, edtEmail, edtPhone, edtUniversity;
    private Button btnSaveProfile;

    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        edtName = findViewById(R.id.edtEditName);
        edtEmail = findViewById(R.id.edtEditEmail);
        edtPhone = findViewById(R.id.edtEditPhone);
        edtUniversity = findViewById(R.id.edtEditUniversity);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);

        userId = getSharedPreferences("StudentMarket", MODE_PRIVATE)
                .getInt("userId", 3);

        findViewById(R.id.tvEditProfileBack).setOnClickListener(v -> finish());

        btnSaveProfile.setOnClickListener(v -> saveProfile());

        loadProfile();
    }

    private void loadProfile() {
        RetrofitClient.getApiService()
                .getProfile(userId)
                .enqueue(new Callback<Profile>() {
                    @Override
                    public void onResponse(Call<Profile> call,
                                           Response<Profile> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Profile profile = response.body();

                            edtName.setText(profile.fullName);
                            edtEmail.setText(profile.email);
                            edtPhone.setText(profile.phone);
                            edtUniversity.setText(profile.university);
                        } else {
                            Toast.makeText(EditProfileActivity.this,
                                    "Không tải được thông tin hồ sơ",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Profile> call, Throwable t) {
                        Toast.makeText(EditProfileActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveProfile() {
        String fullName = edtName.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String university = edtUniversity.getText().toString().trim();

        if (fullName.isEmpty()) {
            edtName.setError("Vui lòng nhập họ và tên");
            edtName.requestFocus();
            return;
        }

        UpdateProfileRequest request =
                new UpdateProfileRequest(fullName, phone, university);

        btnSaveProfile.setEnabled(false);

        RetrofitClient.getApiService()
                .updateProfile(userId, request)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call,
                                           Response<ApiResponse> response) {
                        btnSaveProfile.setEnabled(true);

                        if (response.isSuccessful()) {
                            Toast.makeText(EditProfileActivity.this,
                                    "Cập nhật hồ sơ thành công",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(EditProfileActivity.this,
                                    "Cập nhật thất bại: " + response.code(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        btnSaveProfile.setEnabled(true);

                        Toast.makeText(EditProfileActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
