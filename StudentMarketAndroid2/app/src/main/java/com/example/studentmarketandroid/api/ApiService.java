
package com.example.studentmarketandroid.api;

import com.example.studentmarketandroid.model.Product;
import com.example.studentmarketandroid.model.RegisterRequest;
import com.example.studentmarketandroid.model.ApiResponse;
import com.example.studentmarketandroid.model.LoginRequest;
import com.example.studentmarketandroid.model.ForgotPasswordRequest;
import com.example.studentmarketandroid.model.ResetPasswordRequest;
import com.example.studentmarketandroid.model.Category;
import com.example.studentmarketandroid.model.Seller;
import com.example.studentmarketandroid.model.Profile;
import com.example.studentmarketandroid.Order;
import com.example.studentmarketandroid.model.UpdateProfileRequest;
import retrofit2.http.Header;
import com.example.studentmarketandroid.model.Address;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;

import retrofit2.Call;
import retrofit2.http.Multipart;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.DELETE;
import retrofit2.http.Body;
import retrofit2.http.Query;

public interface ApiService {

    // ================= SẢN PHẨM =================

    @GET("api/products")
    Call<List<Product>> getProducts();

    @GET("api/products/{id}")
    Call<Product> getProductById(@Path("id") int id);

    @GET("api/products/{id}/seller")
    Call<Seller> getProductSeller(@Path("id") int productId);

    @GET("api/products/category/{categoryId}")
    Call<List<Product>> getProductsByCategory(
            @Path("categoryId") int categoryId
    );

    @GET("api/products/search")
    Call<List<Product>> searchProducts(
            @Query("keyword") String keyword
    );

    // LẤY DANH SÁCH SẢN PHẨM CỦA NGƯỜI BÁN
    @GET("api/products/seller/{sellerId}")
    Call<List<Product>> getSellerProducts(
            @Path("sellerId") int sellerId
    );

    // CẬP NHẬT SẢN PHẨM
    @PUT("api/products/{id}")
    Call<Map<String, Object>> updateProduct(
            @Path("id") int productId,
            @Query("sellerId") int sellerId,
            @Body Map<String, Object> request
    );

    // XÓA SẢN PHẨM
    @DELETE("api/products/{id}")
    Call<Map<String, Object>> deleteProduct(
            @Path("id") int productId,
            @Query("sellerId") int sellerId
    );

    // ================= DANH MỤC =================

    @GET("api/categories")
    Call<List<Category>> getCategories();

    // ================= ĐĂNG NHẬP / ĐĂNG KÝ =================

    @POST("api/auth/register")
    Call<ApiResponse> registerAccount(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<ApiResponse> loginAccount(@Body LoginRequest request);

    @POST("api/auth/forgot-password")
    Call<ApiResponse> sendForgotPasswordOtp(
            @Body ForgotPasswordRequest request
    );

    @POST("api/auth/reset-password")
    Call<ApiResponse> resetPassword(
            @Body ResetPasswordRequest request
    );

    // ================= YÊU THÍCH =================

    @GET("api/favorites/{userId}")
    Call<List<Product>> getFavorites(
            @Path("userId") int userId
    );

    @POST("api/favorites")
    Call<Map<String, Object>> addFavorite(
            @Query("userId") int userId,
            @Query("productId") int productId
    );

    @DELETE("api/favorites/{userId}/{productId}")
    Call<Map<String, Object>> removeFavorite(
            @Path("userId") int userId,
            @Path("productId") int productId
    );

    // ================= THÔNG TIN TÀI KHOẢN =================

    @GET("api/profile/{userId}")
    Call<Profile> getProfile(
            @Path("userId") int userId
    );

    @POST("api/auth/change-password")
    Call<ApiResponse> changePassword(
            @Body Map<String, Object> request
    );

    // ================= ĐƠN HÀNG =================

    @GET("api/orders/buyer/{buyerId}")
    Call<List<Order>> getBuyerOrders(
            @Path("buyerId") int buyerId
    );

    @GET("api/orders/seller/{sellerId}")
    Call<List<Order>> getSellerOrders(
            @Path("sellerId") int sellerId
    );

    @POST("api/orders")
    Call<Map<String, Object>> createOrder(
            @Body Map<String, Object> request
    );
    // Người mua xác nhận đã nhận hàng
    @PUT("api/orders/{orderId}/received")
    Call<Map<String, Object>> confirmOrderReceived(
            @Path("orderId") int orderId,
            @Body Map<String, Object> request
    );

    // Người bán cập nhật trạng thái đơn hàng
    @PUT("api/orders/{orderId}/status")
    Call<Map<String, Object>> updateOrderStatus(
            @Path("orderId") int orderId,
            @Body Map<String, Object> request
    );


    // Lấy chi tiết một đơn hàng theo mã đơn
    @GET("api/orders/{orderId}")
    Call<Map<String, Object>> getOrderDetail(
            @Path("orderId") int orderId
    );
    @PUT("api/orders/{orderId}/cancel")
    Call<Map<String, Object>> cancelOrder(
            @Path("orderId") int orderId,
            @Body Map<String, Object> body
    );
    // ================= ĐỊA CHỈ =================

    @GET("api/addresses/user/{userId}")
    Call<List<Address>> getUserAddresses(
            @Path("userId") int userId
    );

    // ================= ĐĂNG SẢN PHẨM =================

    @POST("api/products")
    Call<Map<String, Object>> createProduct(
            @Body Map<String, Object> request
    );

    // Giữ lại để tương thích với SellProductActivity hiện tại
    @POST("api/products")
    Call<Map<String, Object>> createOrderProduct(
            @Body Map<String, Object> request
    );

    // ================= TẢI ẢNH SẢN PHẨM =================

    @Multipart
    @POST("api/products/{id}/image")
    Call<Map<String, Object>> uploadProductImage(
            @Path("id") int productId,
            @Part MultipartBody.Part file
    );
    // ================= CHAT =================

    @POST("api/chat/conversations/{productId}")
    Call<Map<String, Object>> createConversation(
            @Header("Authorization") String authorization,
            @Path("productId") int productId
    );
    // Lấy danh sách thông báo
    @GET("api/notifications/{userId}")
    Call<List<Map<String, Object>>> getNotifications(
            @Path("userId") int userId
    );
    @POST("api/notifications")
    Call<Map<String, Object>> createNotification(
            @Body Map<String, Object> body);

    // Đếm thông báo chưa đọc
    @GET("api/notifications/{userId}/unread-count")
    Call<Map<String, Integer>> getUnreadNotificationCount(
            @Path("userId") int userId
    );

    // Đánh dấu một thông báo đã đọc
    @PUT("api/notifications/{userId}/{notificationId}/read")
    Call<Map<String, Object>> markNotificationAsRead(
            @Path("userId") int userId,
            @Path("notificationId") int notificationId
    );

    // Đánh dấu tất cả đã đọc
    @PUT("api/notifications/{userId}/read-all")
    Call<Map<String, Object>> markAllNotificationsAsRead(
            @Path("userId") int userId
    );
    @PUT("api/profile/{userId}")
    Call<ApiResponse> updateProfile(
            @Path("userId") int userId,
            @Body UpdateProfileRequest request
    );

}

