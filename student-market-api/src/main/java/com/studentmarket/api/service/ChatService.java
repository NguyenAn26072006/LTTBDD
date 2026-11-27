
package com.studentmarket.api.service;

import com.google.firebase.FirebaseApp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.cloud.FirestoreClient;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@Service
public class ChatService {

    private final JdbcTemplate jdbcTemplate;
    private final Firestore firestore;

    public ChatService(
            JdbcTemplate jdbcTemplate,
            FirebaseApp firebaseApp) {

        this.jdbcTemplate = jdbcTemplate;
        this.firestore = FirestoreClient.getFirestore(firebaseApp);
    }

    // TẠO HOẶC TÌM CUỘC TRÒ CHUYỆN
    public Map<String, Object> createOrGetConversation(
            String buyerUid,
            int productId) {

        // TÌM NGƯỜI MUA
        List<Map<String, Object>> buyers =
                jdbcTemplate.queryForList(
                        """
                        SELECT id, full_name
                        FROM users
                        WHERE firebase_uid = ?
                        """,
                        buyerUid
                );

        if (buyers.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Không tìm thấy tài khoản người mua"
            );
        }

        Map<String, Object> buyer = buyers.get(0);

        int buyerId = ((Number) buyer.get("id")).intValue();

        // TÌM SẢN PHẨM VÀ NGƯỜI BÁN
        List<Map<String, Object>> products =
                jdbcTemplate.queryForList(
                        """
                        SELECT
                            p.id,
                            p.name,
                            p.seller_id,
                            u.firebase_uid AS seller_uid,
                            u.full_name AS seller_name
                        FROM products p
                        JOIN users u ON p.seller_id = u.id
                        WHERE p.id = ?
                        """,
                        productId
                );

        if (products.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm"
            );
        }

        Map<String, Object> product = products.get(0);

        int sellerId =
                ((Number) product.get("seller_id")).intValue();

        String sellerUid =
                (String) product.get("seller_uid");

        if (sellerUid == null || sellerUid.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Người bán chưa có Firebase UID"
            );
        }

        // KHÔNG CHO NGƯỜI BÁN NHẮN TIN VỚI CHÍNH MÌNH
        if (buyerId == sellerId) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bạn không thể nhắn tin cho chính mình"
            );
        }

        // ID CUỘC TRÒ CHUYỆN CỐ ĐỊNH
        String conversationId =
                productId + "_" + buyerId + "_" + sellerId;

        DocumentReference conversationRef =
                firestore.collection("conversations")
                        .document(conversationId);

        try {
            // KIỂM TRA CUỘC TRÒ CHUYỆN ĐÃ TỒN TẠI CHƯA
            DocumentSnapshot snapshot =
                    conversationRef.get().get();

            if (!snapshot.exists()) {

                Map<String, Object> data = new HashMap<>();

                data.put("buyerUid", buyerUid);
                data.put("sellerUid", sellerUid);

                data.put("buyerId", buyerId);
                data.put("sellerId", sellerId);

                data.put("productId",
                        String.valueOf(productId));

                data.put("productName", product.get("name"));
                data.put("buyerName", buyer.get("full_name"));
                data.put("sellerName", product.get("seller_name"));

                data.put("lastMessage", "");
                data.put("createdAt", FieldValue.serverTimestamp());
                data.put("updatedAt", FieldValue.serverTimestamp());

                // TẠO CUỘC TRÒ CHUYỆN TRÊN FIRESTORE
                conversationRef.set(data).get();
            }

            // TRẢ KẾT QUẢ VỀ ANDROID
            Map<String, Object> result = new HashMap<>();

            result.put("success", true);
            result.put("conversationId", conversationId);
            result.put("buyerUid", buyerUid);
            result.put("sellerUid", sellerUid);
            result.put("buyerId", buyerId);
            result.put("sellerId", sellerId);
            result.put("productId", productId);
            result.put("productName", product.get("name"));
            result.put("sellerName", product.get("seller_name"));

            return result;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Xử lý cuộc trò chuyện bị gián đoạn"
            );

        } catch (ExecutionException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể kết nối Firestore",
                    e
            );
        }
    }
}
