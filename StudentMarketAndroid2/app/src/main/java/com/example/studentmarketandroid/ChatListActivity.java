
package com.example.studentmarketandroid;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatListActivity extends AppCompatActivity {

    private LinearLayout layoutConversationList;
    private TextView tvEmptyConversations;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private ListenerRegistration buyerListener;
    private ListenerRegistration sellerListener;

    private final List<DocumentSnapshot> buyerConversations =
            new ArrayList<>();

    private final List<DocumentSnapshot> sellerConversations =
            new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        layoutConversationList =
                findViewById(R.id.layoutConversationList);

        tvEmptyConversations =
                findViewById(R.id.tvEmptyConversations);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            finish();
            return;
        }

        android.util.Log.d(
                "CHAT_DEBUG",
                "Firebase UID: " + currentUser.getUid()
        );

        db = FirebaseFirestore.getInstance();

        loadConversations();
    }

    // TẢI DANH SÁCH CUỘC TRÒ CHUYỆN
    private void loadConversations() {

        // Cuộc trò chuyện mà người dùng là người mua
        buyerListener = db.collection("conversations")
                .whereEqualTo("buyerUid", currentUser.getUid())
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }

                    buyerConversations.clear();

                    if (snapshot != null) {
                        buyerConversations.addAll(
                                snapshot.getDocuments()
                        );
                    }

                    showConversations();
                });

        // Cuộc trò chuyện mà người dùng là người bán
        sellerListener = db.collection("conversations")
                .whereEqualTo("sellerUid", currentUser.getUid())
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        showError(error.getMessage());
                        return;
                    }

                    sellerConversations.clear();

                    if (snapshot != null) {
                        sellerConversations.addAll(
                                snapshot.getDocuments()
                        );
                    }

                    showConversations();
                });
    }

    // HIỂN THỊ LỖI
    private void showError(String errorMessage) {

        tvEmptyConversations.setVisibility(View.VISIBLE);

        tvEmptyConversations.setText(
                "Không tải được tin nhắn: " + errorMessage
        );
    }

    // GỘP VÀ HIỂN THỊ DANH SÁCH
    private void showConversations() {

        Map<String, DocumentSnapshot> uniqueConversations =
                new HashMap<>();

        for (DocumentSnapshot doc : buyerConversations) {
            uniqueConversations.put(doc.getId(), doc);
        }

        for (DocumentSnapshot doc : sellerConversations) {
            uniqueConversations.put(doc.getId(), doc);
        }

        List<DocumentSnapshot> conversations =
                new ArrayList<>(uniqueConversations.values());

        // Sắp xếp cuộc trò chuyện mới nhất lên đầu
        Collections.sort(conversations, (a, b) -> {

            Timestamp timeA = a.getTimestamp("updatedAt");
            Timestamp timeB = b.getTimestamp("updatedAt");

            if (timeA == null && timeB == null) return 0;
            if (timeA == null) return 1;
            if (timeB == null) return -1;

            return timeB.compareTo(timeA);
        });

        layoutConversationList.removeAllViews();

        if (conversations.isEmpty()) {

            tvEmptyConversations.setVisibility(View.VISIBLE);

            tvEmptyConversations.setText(
                    "Bạn chưa có cuộc trò chuyện nào"
            );

            return;
        }

        tvEmptyConversations.setVisibility(View.GONE);

        for (DocumentSnapshot document : conversations) {
            addConversationItem(document);
        }
    }

    // TẠO GIAO DIỆN TỪNG CUỘC TRÒ CHUYỆN
    private void addConversationItem(DocumentSnapshot document) {

        String conversationId = document.getId();

        String buyerUid = document.getString("buyerUid");
        String buyerName = document.getString("buyerName");
        String sellerName = document.getString("sellerName");
        String productName = document.getString("productName");
        String lastMessage = document.getString("lastMessage");

        boolean isBuyer = currentUser.getUid().equals(buyerUid);

        String otherName = isBuyer ? sellerName : buyerName;

        if (otherName == null || otherName.trim().isEmpty()) {
            otherName = "Người dùng Student Market";
        }

        if (productName == null || productName.isEmpty()) {
            productName = "Sản phẩm";
        }

        if (lastMessage == null || lastMessage.isEmpty()) {
            lastMessage = "Bắt đầu cuộc trò chuyện";
        }

        // Khung hội thoại
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(16, 12, 16, 12);

        LinearLayout.LayoutParams itemParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        item.setLayoutParams(itemParams);
        item.setBackgroundResource(
                android.R.drawable.list_selector_background
        );

        // Ảnh đại diện dạng chữ cái
        TextView avatar = new TextView(this);

        avatar.setText(
                otherName.substring(0, 1).toUpperCase()
        );

        avatar.setTextColor(Color.WHITE);
        avatar.setTextSize(19);
        avatar.setTypeface(null, Typeface.BOLD);
        avatar.setGravity(Gravity.CENTER);

        GradientDrawable avatarBackground =
                new GradientDrawable();

        avatarBackground.setColor(Color.rgb(36, 119, 232));
        avatarBackground.setShape(GradientDrawable.OVAL);

        avatar.setBackground(avatarBackground);

        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(48, 48);

        item.addView(avatar, avatarParams);

        // Nội dung hội thoại
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams contentParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        contentParams.setMargins(12, 0, 0, 0);

        item.addView(content, contentParams);

        // Tên người chat
        TextView name = new TextView(this);
        name.setText(otherName);
        name.setTextColor(Color.rgb(35, 35, 35));
        name.setTextSize(16);
        name.setTypeface(null, Typeface.BOLD);

        content.addView(name);

        // Tên sản phẩm
        TextView product = new TextView(this);
        product.setText(productName);
        product.setTextColor(Color.rgb(36, 119, 232));
        product.setTextSize(12);
        product.setMaxLines(1);

        content.addView(product);

        // Tin nhắn cuối
        TextView message = new TextView(this);
        message.setText(lastMessage);
        message.setTextColor(Color.GRAY);
        message.setTextSize(13);
        message.setMaxLines(1);

        content.addView(message);

        final String finalProductName = productName;
        final String finalOtherName = otherName;

        // Nhấn để mở cuộc trò chuyện
        item.setOnClickListener(v -> {

            android.content.Intent intent =
                    new android.content.Intent(
                            ChatListActivity.this,
                            ChatActivity.class
                    );

            intent.putExtra("conversationId", conversationId);
            intent.putExtra("productName", finalProductName);
            intent.putExtra("sellerName", finalOtherName);

            startActivity(intent);
        });

        layoutConversationList.addView(item);

        // Đường phân cách
        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(238, 238, 238));

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1
                );

        layoutConversationList.addView(divider, dividerParams);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (buyerListener != null) {
            buyerListener.remove();
        }

        if (sellerListener != null) {
            sellerListener.remove();
        }
    }
}
