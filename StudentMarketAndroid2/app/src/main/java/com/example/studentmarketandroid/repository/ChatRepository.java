
package com.example.studentmarketandroid.repository;

import com.example.studentmarketandroid.api.RetrofitClient;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatRepository {

    // Callback trả kết quả về màn hình Android
    public interface ChatCallback {
        void onSuccess(Map<String, Object> result);
        void onError(String message);
    }

    // TẠO HOẶC LẤY CUỘC TRÒ CHUYỆN
    public static void createConversation(
            int productId,
            ChatCallback callback) {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        // Kiểm tra người dùng đã đăng nhập Firebase chưa
        if (user == null) {
            callback.onError("Bạn chưa đăng nhập Firebase");
            return;
        }

        // Lấy Firebase ID Token mới nhất
        user.getIdToken(false)
                .addOnSuccessListener(tokenResult -> {

                    String idToken = tokenResult.getToken();

                    if (idToken == null || idToken.isEmpty()) {
                        callback.onError(
                                "Không lấy được Firebase ID Token"
                        );
                        return;
                    }

                    // Gọi API Backend
                    RetrofitClient.getApiService()
                            .createConversation(
                                    "Bearer " + idToken,
                                    productId
                            )
                            .enqueue(new Callback<Map<String, Object>>() {

                                @Override
                                public void onResponse(
                                        Call<Map<String, Object>> call,
                                        Response<Map<String, Object>> response) {

                                    if (response.isSuccessful()
                                            && response.body() != null) {

                                        callback.onSuccess(
                                                response.body()
                                        );

                                    } else {

                                        callback.onError(
                                                "Không tạo được cuộc trò chuyện. Mã lỗi: "
                                                        + response.code()
                                        );
                                    }
                                }

                                @Override
                                public void onFailure(
                                        Call<Map<String, Object>> call,
                                        Throwable t) {

                                    callback.onError(
                                            "Lỗi kết nối: " + t.getMessage()
                                    );
                                }
                            });

                })
                .addOnFailureListener(e ->
                        callback.onError(
                                "Lỗi lấy Firebase ID Token: "
                                        + e.getMessage()
                        )
                );
    }
}
