
package com.example.studentmarketandroid;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.ApiResponse;
import com.example.studentmarketandroid.model.Profile;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SettingsActivity extends AppCompatActivity {

    private TextView tvSettingsBack;
    private TextView tvSettingsName;
    private TextView tvSettingsUniversity;

    private TextView btnChangePassword;
    private TextView btnSocialAccounts;
    private TextView btnDeleteAccount;
    private TextView btnLanguage;
    private TextView btnTerms;
    private TextView btnPrivacy;
    private TextView btnChatSupport;
    private TextView btnSettingsLogout;

    private Switch swPushNotifications;
    private Switch swDarkMode;

    private SharedPreferences preferences;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        preferences = getSharedPreferences(
                "StudentMarket", MODE_PRIVATE
        );

        boolean darkMode = preferences.getBoolean("darkMode", false);

        AppCompatDelegate.setDefaultNightMode(
                darkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        userId = preferences.getInt("userId", -1);

        initViews();
        loadProfile();
        setupListeners();
    }

    private void initViews() {

        tvSettingsBack = findViewById(R.id.tvSettingsBack);
        tvSettingsName = findViewById(R.id.tvSettingsName);
        tvSettingsUniversity = findViewById(R.id.tvSettingsUniversity);

        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnSocialAccounts = findViewById(R.id.btnSocialAccounts);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);
        btnLanguage = findViewById(R.id.btnLanguage);
        btnTerms = findViewById(R.id.btnTerms);
        btnPrivacy = findViewById(R.id.btnPrivacy);
        btnChatSupport = findViewById(R.id.btnChatSupport);
        btnSettingsLogout = findViewById(R.id.btnSettingsLogout);

        swPushNotifications = findViewById(R.id.swPushNotifications);
        swDarkMode = findViewById(R.id.swDarkMode);

        swPushNotifications.setChecked(
                preferences.getBoolean("pushNotifications", true)
        );

        swDarkMode.setChecked(
                preferences.getBoolean("darkMode", false)
        );
    }

    private void setupListeners() {

        tvSettingsBack.setOnClickListener(v -> finish());

        // Đổi mật khẩu
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        // Liên kết mạng xã hội
        btnSocialAccounts.setOnClickListener(v ->
                showMessage(
                        "Liên kết mạng xã hội",
                        "Chức năng Google/Facebook cần cấu hình OAuth. "
                                + "Ứng dụng hiện chưa có kết nối này."
                )
        );

        // Xóa tài khoản
        btnDeleteAccount.setOnClickListener(v ->
                showMessage(
                        "Xóa tài khoản",
                        "Chức năng xóa tài khoản chưa được bật vì backend "
                                + "chưa có API xử lý. Dữ liệu đơn hàng cần được bảo toàn."
                )
        );

        // Ngôn ngữ
        btnLanguage.setOnClickListener(v ->
                showMessage(
                        "Ngôn ngữ",
                        "Phiên bản hiện tại đang sử dụng Tiếng Việt."
                )
        );

        // Điều khoản
        btnTerms.setOnClickListener(v ->
                showMessage(
                        "Điều khoản sử dụng",
                        "1. Người dùng cung cấp thông tin chính xác.\n\n"
                                + "2. Không đăng sản phẩm bị cấm hoặc vi phạm pháp luật.\n\n"
                                + "3. Người mua và người bán có trách nhiệm trao đổi "
                                + "trung thực về sản phẩm và giao dịch.\n\n"
                                + "4. Không sử dụng Student Market để lừa đảo, spam "
                                + "hoặc gây ảnh hưởng đến người dùng khác."
                )
        );

        // Chính sách bảo mật
        btnPrivacy.setOnClickListener(v ->
                showMessage(
                        "Chính sách bảo mật",
                        "Student Market sử dụng thông tin tài khoản để cung cấp "
                                + "các chức năng mua bán.\n\n"
                                + "Thông tin tài khoản và dữ liệu giao dịch được "
                                + "lưu trữ trong hệ thống ứng dụng.\n\n"
                                + "Người dùng cần bảo vệ mật khẩu và không chia sẻ "
                                + "thông tin đăng nhập cho người khác."
                )
        );

        // Hỗ trợ
        btnChatSupport.setOnClickListener(v ->
                showMessage(
                        "Hỗ trợ Student Market",
                        "Chức năng chat hỗ trợ trực tuyến chưa được kết nối "
                                + "với hệ thống tiếp nhận tin nhắn."
                )
        );

        // Lưu tùy chọn thông báo
        swPushNotifications.setOnCheckedChangeListener(
                (buttonView, isChecked) ->
                        preferences.edit()
                                .putBoolean("pushNotifications", isChecked)
                                .apply()
        );

        // Áp dụng chế độ tối
        swDarkMode.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    preferences.edit()
                            .putBoolean("darkMode", isChecked)
                            .apply();

                    AppCompatDelegate.setDefaultNightMode(
                            isChecked
                                    ? AppCompatDelegate.MODE_NIGHT_YES
                                    : AppCompatDelegate.MODE_NIGHT_NO
                    );
                }
        );

        // Đăng xuất
        btnSettingsLogout.setOnClickListener(v -> logout());
    }

    // Lấy thông tin tài khoản từ API
    private void loadProfile() {

        if (userId <= 0) {
            tvSettingsName.setText("Chưa đăng nhập");
            tvSettingsUniversity.setText("");
            return;
        }

        RetrofitClient.getApiService()
                .getProfile(userId)
                .enqueue(new Callback<Profile>() {

                    @Override
                    public void onResponse(
                            Call<Profile> call,
                            Response<Profile> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Profile profile = response.body();

                            tvSettingsName.setText(
                                    profile.fullName == null
                                            ? "Người dùng"
                                            : profile.fullName
                            );

                            tvSettingsUniversity.setText(
                                    profile.university == null
                                            ? "Chưa cập nhật trường học"
                                            : profile.university
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Profile> call,
                            Throwable t) {

                        Toast.makeText(
                                SettingsActivity.this,
                                "Không tải được thông tin tài khoản",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // Hiển thị hộp thoại đổi mật khẩu
    private void showChangePasswordDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 10, 40, 10);

        EditText edtCurrentPassword = createPasswordInput(
                "Mật khẩu hiện tại"
        );

        EditText edtNewPassword = createPasswordInput(
                "Mật khẩu mới (ít nhất 8 ký tự)"
        );

        EditText edtConfirmPassword = createPasswordInput(
                "Xác nhận mật khẩu mới"
        );

        layout.addView(edtCurrentPassword);
        layout.addView(edtNewPassword);
        layout.addView(edtConfirmPassword);

        new AlertDialog.Builder(this)
                .setTitle("Đổi mật khẩu")
                .setView(layout)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xác nhận", (dialog, which) -> {

                    String currentPassword =
                            edtCurrentPassword.getText().toString();

                    String newPassword =
                            edtNewPassword.getText().toString();

                    String confirmPassword =
                            edtConfirmPassword.getText().toString();

                    if (currentPassword.isEmpty()
                            || newPassword.isEmpty()
                            || confirmPassword.isEmpty()) {

                        showToast("Vui lòng nhập đầy đủ thông tin");
                        return;
                    }

                    if (newPassword.length() < 8) {
                        showToast("Mật khẩu mới phải có ít nhất 8 ký tự");
                        return;
                    }

                    if (!newPassword.equals(confirmPassword)) {
                        showToast("Mật khẩu xác nhận không khớp");
                        return;
                    }

                    changePassword(currentPassword, newPassword);
                })
                .show();
    }

    private EditText createPasswordInput(String hint) {

        EditText editText = new EditText(this);

        editText.setHint(hint);
        editText.setSingleLine(true);
        editText.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        return editText;
    }

    // Gọi API đổi mật khẩu
    private void changePassword(
            String currentPassword,
            String newPassword) {

        if (userId <= 0) {
            showToast("Không tìm thấy tài khoản đăng nhập");
            return;
        }

        Map<String, Object> request = new HashMap<>();

        request.put("userId", userId);
        request.put("currentPassword", currentPassword);
        request.put("newPassword", newPassword);

        RetrofitClient.getApiService()
                .changePassword(request)
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response) {

                        ApiResponse result = response.body();

                        if (response.isSuccessful()
                                && result != null
                                && result.success) {

                            showToast("Đổi mật khẩu thành công");

                        } else if (result != null) {

                            showToast(result.message);

                        } else {

                            showToast("Đổi mật khẩu thất bại");
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t) {

                        showToast("Không thể kết nối máy chủ");
                    }
                });
    }

    private void showMessage(String title, String message) {

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void logout() {

        new AlertDialog.Builder(this)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đăng xuất", (dialog, which) -> {

                    preferences.edit().clear().apply();

                    Intent intent = new Intent(
                            SettingsActivity.this,
                            LoginActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(intent);
                    finish();
                })
                .show();
    }

    private void showToast(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
