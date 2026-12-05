
package com.example.studentmarketandroid;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatActivity extends AppCompatActivity {

    private TextView tvChatName;
    private TextView btnChatBack;
    private EditText edtChatMessage;
    private TextView btnChatSend;
    private LinearLayout layoutMessages;
    private ScrollView scrollChat;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private ListenerRegistration messageListener;

    private String conversationId;
    private String productName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
// Tự động đẩy giao diện lên khi bàn phím xuất hiện
        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );
        // Ánh xạ giao diện
        tvChatName = findViewById(R.id.tvChatName);
        btnChatBack = findViewById(R.id.btnChatBack);
        edtChatMessage = findViewById(R.id.edtChatMessage);
        btnChatSend = findViewById(R.id.btnChatSend);
        // Khi chọn ô nhập tin nhắn, tự cuộn xuống cuối
        edtChatMessage.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                scrollChat.postDelayed(() ->
                        scrollChat.fullScroll(View.FOCUS_DOWN), 200);
            }
        });
        layoutMessages = findViewById(R.id.layoutMessages);
        scrollChat = findViewById(R.id.scrollChat);

        // Lấy thông tin cuộc trò chuyện
        conversationId = getIntent().getStringExtra("conversationId");
        productName = getIntent().getStringExtra("productName");

        String sellerName = getIntent().getStringExtra("sellerName");

        if (sellerName != null) {
            tvChatName.setText(sellerName);
        }

        if (conversationId == null || conversationId.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy cuộc trò chuyện",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Kiểm tra đăng nhập Firebase
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Bạn chưa đăng nhập",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        btnChatBack.setOnClickListener(v -> finish());

        btnChatSend.setOnClickListener(v -> sendMessage());

        listenForMessages();
    }

    // Lắng nghe tin nhắn realtime
    private void listenForMessages() {

        messageListener = db.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        Toast.makeText(this,
                                "Lỗi tải tin nhắn: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (snapshot == null) return;

                    layoutMessages.removeAllViews();

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        String senderUid = document.getString("senderUid");
                        String content = document.getString("content");

                        if (content == null) continue;

                        boolean isMine = currentUser.getUid().equals(senderUid);

                        addMessageToScreen(content, isMine);
                    }

                    scrollChat.post(() ->
                            scrollChat.fullScroll(View.FOCUS_DOWN));
                });
    }

    // Hiển thị từng tin nhắn
    private void addMessageToScreen(String content, boolean isMine) {

        LinearLayout row = new LinearLayout(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        row.setGravity(isMine ? Gravity.END : Gravity.START);
        row.setPadding(0, 5, 0, 5);

        TextView messageView = new TextView(this);
        messageView.setText(content);
        messageView.setTextSize(15);
        messageView.setTextColor(isMine ? Color.WHITE : Color.BLACK);
        messageView.setPadding(14, 10, 14, 10);

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(20);

        if (isMine) {
            background.setColor(Color.rgb(36, 119, 232));
        } else {
            background.setColor(Color.rgb(238, 240, 243));
        }

        messageView.setBackground(background);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.width = LinearLayout.LayoutParams.WRAP_CONTENT;
        params.setMargins(0, 2, 0, 2);
        params.gravity = isMine ? Gravity.END : Gravity.START;

        messageView.setMaxWidth(
                (int) (getResources().getDisplayMetrics().widthPixels * 0.75)
        );

        row.addView(messageView, params);
        layoutMessages.addView(row);
    }

    // Tạo thông báo cho người nhận trong SQLite
    private void createChatNotification() {

        db.collection("conversations")
                .document(conversationId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) return;

                    String buyerUid = document.getString("buyerUid");
                    String sellerUid = document.getString("sellerUid");

                    String buyerName = document.getString("buyerName");
                    String sellerName = document.getString("sellerName");

                    Long buyerIdValue = document.getLong("buyerId");
                    Long sellerIdValue = document.getLong("sellerId");

                    if (buyerIdValue == null || sellerIdValue == null) {
                        android.util.Log.e("CHAT_NOTIFY",
                                "Thiếu buyerId hoặc sellerId");
                        return;
                    }

                    int buyerId = buyerIdValue.intValue();
                    int sellerId = sellerIdValue.intValue();

                    String currentUid = currentUser.getUid();

                    int senderId;
                    int recipientId;
                    String senderName;

                    if (currentUid.equals(buyerUid)) {

                        senderId = buyerId;
                        recipientId = sellerId;
                        senderName = buyerName;

                    } else if (currentUid.equals(sellerUid)) {

                        senderId = sellerId;
                        recipientId = buyerId;
                        senderName = sellerName;

                    } else {
                        android.util.Log.e("CHAT_NOTIFY",
                                "Người gửi không thuộc cuộc trò chuyện");
                        return;
                    }

                    // Kiểm tra ID người đăng nhập trên Android
                    SharedPreferences preferences =
                            getSharedPreferences("StudentMarket", MODE_PRIVATE);

                    int localUserId = preferences.getInt("userId", -1);

                    if (localUserId > 0 && localUserId != senderId) {
                        android.util.Log.e("CHAT_NOTIFY",
                                "Firebase UID và userId không khớp");
                        return;
                    }

                    if (recipientId <= 0) return;

                    if (senderName == null || senderName.trim().isEmpty()) {
                        senderName = "Người dùng Student Market";
                    }

                    String notificationContent =
                            "Bạn có tin nhắn mới từ " + senderName;

                    if (productName != null && !productName.trim().isEmpty()) {
                        notificationContent += " về sản phẩm " + productName;
                    }

                    Map<String, Object> body = new HashMap<>();
                    body.put("userId", recipientId);
                    body.put("title", "Tin nhắn mới");
                    body.put("content", notificationContent);
                    body.put("type", "MESSAGE:" + conversationId);

                    RetrofitClient.getApiService()
                            .createNotification(body)
                            .enqueue(new Callback<Map<String, Object>>() {

                                @Override
                                public void onResponse(
                                        Call<Map<String, Object>> call,
                                        Response<Map<String, Object>> response) {

                                    if (response.isSuccessful()) {
                                        android.util.Log.d("CHAT_NOTIFY",
                                                "Đã tạo thông báo cho userId: "
                                                        + recipientId);
                                    } else {
                                        android.util.Log.e("CHAT_NOTIFY",
                                                "API tạo thông báo lỗi: "
                                                        + response.code());
                                    }
                                }

                                @Override
                                public void onFailure(
                                        Call<Map<String, Object>> call,
                                        Throwable t) {

                                    android.util.Log.e("CHAT_NOTIFY",
                                            "Không kết nối được API thông báo", t);
                                }
                            });

                })
                .addOnFailureListener(e ->
                        android.util.Log.e("CHAT_NOTIFY",
                                "Không lấy được thông tin cuộc trò chuyện", e));
    }

    // Gửi tin nhắn
    private void sendMessage() {

        String content = edtChatMessage.getText().toString().trim();

        if (content.isEmpty()) {
            return;
        }

        if (content.length() > 5000) {
            Toast.makeText(this, "Tin nhắn tối đa 5000 ký tự",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnChatSend.setEnabled(false);

        Map<String, Object> message = new HashMap<>();
        message.put("senderUid", currentUser.getUid());
        message.put("content", content);
        message.put("createdAt", FieldValue.serverTimestamp());

        db.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .add(message)
                .addOnSuccessListener(documentReference -> {

                    // Tạo thông báo cho người nhận
                    createChatNotification();

                    // Cập nhật tin nhắn cuối cùng
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("lastMessage", content);
                    updates.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("conversations")
                            .document(conversationId)
                            .update(updates)
                            .addOnSuccessListener(unused -> {
                                edtChatMessage.setText("");
                                btnChatSend.setEnabled(true);
                            })
                            .addOnFailureListener(e -> {
                                edtChatMessage.setText("");
                                btnChatSend.setEnabled(true);

                                Toast.makeText(this,
                                        "Đã gửi tin nhắn nhưng chưa cập nhật được cuộc trò chuyện",
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    btnChatSend.setEnabled(true);

                    Toast.makeText(this,
                            "Không gửi được tin nhắn: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (messageListener != null) {
            messageListener.remove();
        }
    }
}
