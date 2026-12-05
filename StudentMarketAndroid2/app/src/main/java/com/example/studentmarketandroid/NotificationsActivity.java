
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationsActivity extends AppCompatActivity {

    private LinearLayout layoutNotifications;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        layoutNotifications = findViewById(R.id.layoutNotifications);

        userId = getSharedPreferences("StudentMarket", MODE_PRIVATE)
                .getInt("userId", -1);

        if (userId == -1) {
            Toast.makeText(this, "Vui lòng đăng nhập lại",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadNotifications();
    }

    // Tải danh sách thông báo
    private void loadNotifications() {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getNotifications(userId).enqueue(
                new Callback<List<Map<String, Object>>>() {

                    @Override
                    public void onResponse(
                            Call<List<Map<String, Object>>> call,
                            Response<List<Map<String, Object>>> response) {

                        if (response.isSuccessful() && response.body() != null) {
                            showNotifications(response.body());
                        } else {
                            Toast.makeText(
                                    NotificationsActivity.this,
                                    "Không tải được thông báo",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Map<String, Object>>> call,
                            Throwable t) {

                        Toast.makeText(
                                NotificationsActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    // Hiển thị danh sách thông báo
    private void showNotifications(List<Map<String, Object>> notifications) {

        layoutNotifications.removeAllViews();

        if (notifications.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Bạn chưa có thông báo nào");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(20, 40, 20, 40);
            layoutNotifications.addView(empty);
            return;
        }

        for (Map<String, Object> notification : notifications) {

            View item = getLayoutInflater().inflate(
                    R.layout.item_notification,
                    layoutNotifications,
                    false
            );

            TextView icon = item.findViewById(R.id.tvNotificationIcon);
            TextView title = item.findViewById(R.id.tvNotificationTitle);
            TextView body = item.findViewById(R.id.tvNotificationBody);

            String titleText = String.valueOf(notification.get("title"));
            String contentText = String.valueOf(notification.get("content"));
            String type = String.valueOf(notification.get("type"));

            title.setText(titleText);
            body.setText(contentText);

            // Phân biệt thông báo tin nhắn và đơn hàng
            if (type.startsWith("MESSAGE:")) {
                icon.setText("✉");
            } else if (type.startsWith("ORDER:")) {
                icon.setText("▣");
            } else {
                icon.setText("●");
            }

            // Kiểm tra trạng thái đã đọc
            Object readValue = notification.get("is_read");
            boolean isRead = false;

            if (readValue != null) {
                try {
                    isRead = Double.parseDouble(readValue.toString()) == 1.0;
                } catch (NumberFormatException e) {
                    isRead = false;
                }
            }

            if (!isRead) {
                title.setText(titleText + " • Mới");
            }

            // Lấy ID thông báo
            int notificationId;

            try {
                notificationId = (int) Double.parseDouble(
                        notification.get("id").toString()
                );
            } catch (Exception e) {
                continue;
            }

            // Xử lý khi nhấn thông báo
            item.setOnClickListener(v -> {

                // Đánh dấu đã đọc
                markAsRead(notificationId);

                title.setText(titleText);

                // Thông báo tin nhắn
                if (type.startsWith("MESSAGE:")) {

                    String conversationId =
                            type.substring("MESSAGE:".length()).trim();

                    if (conversationId.isEmpty()) {
                        Toast.makeText(this,
                                "Không tìm thấy cuộc trò chuyện",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Intent intent = new Intent(
                            NotificationsActivity.this,
                            ChatActivity.class
                    );

                    intent.putExtra("conversationId", conversationId);
                    intent.putExtra("sellerName", "Cuộc trò chuyện");

                    startActivity(intent);
                }

                // Thông báo đơn hàng
                else if (type.startsWith("ORDER:")) {

                    String orderIdText =
                            type.substring("ORDER:".length()).trim();

                    try {
                        int orderId = Integer.parseInt(orderIdText);

                        Intent intent = new Intent(
                                NotificationsActivity.this,
                                OrderDetailActivity.class
                        );

                        intent.putExtra("orderId", orderId);
                        startActivity(intent);

                    } catch (NumberFormatException e) {
                        Toast.makeText(this,
                                "Mã đơn hàng không hợp lệ",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });

            layoutNotifications.addView(item);
        }
    }

    // Đánh dấu thông báo đã đọc
    private void markAsRead(int notificationId) {

        ApiService apiService = RetrofitClient.getApiService();

        apiService.markNotificationAsRead(userId, notificationId)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (response.isSuccessful()) {
                            android.util.Log.d("NOTIFICATION",
                                    "Đã đánh dấu thông báo đã đọc");
                        } else {
                            Toast.makeText(
                                    NotificationsActivity.this,
                                    "Không thể cập nhật thông báo",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        Toast.makeText(
                                NotificationsActivity.this,
                                "Không thể cập nhật thông báo",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }
}
