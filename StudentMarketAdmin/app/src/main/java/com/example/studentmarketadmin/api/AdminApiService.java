
package com.example.studentmarketadmin.api;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Query;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.DELETE;

public interface AdminApiService {

    // ================= ĐĂNG NHẬP =================

    @POST("api/auth/login")
    Call<Map<String, Object>> loginAdmin(
            @Body Map<String, Object> request
    );

    // ================= SẢN PHẨM =================

    @GET("api/products")
    Call<List<Map<String, Object>>> getProducts();

    // ================= DANH MỤC =================

    @GET("api/categories")
    Call<List<Map<String, Object>>> getCategories();

    // ================= QUẢN LÝ NGƯỜI DÙNG =================

    @GET("api/admin/users")
    Call<List<Map<String, Object>>> getAdminUsers(
            @Query("search") String search
    );

    @PUT("api/admin/users/{id}/status")
    Call<Map<String, Object>> updateUserStatus(
            @Path("id") int userId,
            @Body Map<String, String> request
    );

    @GET("api/admin/users/summary")
    Call<Map<String, Object>> getUserSummary();

    @PUT("api/admin/users/{id}")
    Call<Map<String, Object>> updateAdminUser(
            @Path("id") int userId,
            @Body Map<String, String> request
    );

    // ================= QUẢN LÝ SẢN PHẨM ADMIN =================

    @GET("api/admin/products")
    Call<List<Map<String, Object>>> getAdminProducts();

    @PUT("api/admin/products/{id}/status")
    Call<Map<String, Object>> updateAdminProductStatus(
            @Path("id") int productId,
            @Body Map<String, String> request
    );

    @DELETE("api/admin/products/{id}")
    Call<Map<String, Object>> deleteAdminProduct(
            @Path("id") int productId
    );

    // ================= QUẢN LÝ ĐƠN HÀNG ADMIN =================

    @GET("api/admin/orders")
    Call<List<Map<String, Object>>> getAdminOrders(
            @Query("search") String search,
            @Query("status") String status
    );
}
