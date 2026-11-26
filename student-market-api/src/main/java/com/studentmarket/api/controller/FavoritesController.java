
package com.studentmarket.api.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/favorites")
public class FavoritesController {

    private final JdbcTemplate jdbcTemplate;

    public FavoritesController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Lấy danh sách sản phẩm yêu thích
    @GetMapping("/{userId}")
    public List<Map<String, Object>> getFavorites(
            @PathVariable int userId) {

        String sql = """
            SELECT
                p.*,
                u.full_name AS seller_name,
                u.university AS seller_university,
                f.created_at AS favorite_created_at
            FROM favorites f
            JOIN products p ON f.product_id = p.id
            LEFT JOIN users u ON p.seller_id = u.id
            WHERE f.user_id = ?
            ORDER BY f.created_at DESC
            """;

        return jdbcTemplate.queryForList(sql, userId);
    }

    // Thêm sản phẩm yêu thích
    @PostMapping
    public Map<String, Object> addFavorite(
            @RequestParam int userId,
            @RequestParam int productId) {

        Map<String, Object> result = new HashMap<>();

        String sql = """
            INSERT INTO favorites (user_id, product_id)
            SELECT ?, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM favorites
                WHERE user_id = ? AND product_id = ?
            )
            """;

        int inserted = jdbcTemplate.update(
                sql, userId, productId, userId, productId);

        result.put("success", true);
        result.put("message", inserted > 0
                ? "Đã thêm vào yêu thích."
                : "Sản phẩm đã có trong danh sách yêu thích.");

        return result;
    }

    // Xóa sản phẩm yêu thích
    @DeleteMapping("/{userId}/{productId}")
    public Map<String, Object> removeFavorite(
            @PathVariable int userId,
            @PathVariable int productId) {

        jdbcTemplate.update(
                "DELETE FROM favorites WHERE user_id = ? AND product_id = ?",
                userId, productId);

        Map<String, Object> result = new HashMap<>();

        result.put("success", true);
        result.put("message", "Đã xóa sản phẩm khỏi yêu thích.");

        return result;
    }
}
