
package com.studentmarket.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final JdbcTemplate jdbcTemplate;

    public AdminProductController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Lấy toàn bộ sản phẩm kèm ảnh đại diện và người bán
    @GetMapping
    public List<Map<String, Object>> getAllProducts() {

        String sql =
                "SELECT p.*, " +
                        "u.full_name AS seller_name, " +
                        "(SELECT pi.image_url " +
                        " FROM product_images pi " +
                        " WHERE pi.product_id = p.id " +
                        " ORDER BY pi.sort_order ASC, pi.id ASC " +
                        " LIMIT 1) AS cover_image_url " +
                        "FROM products p " +
                        "LEFT JOIN users u ON p.seller_id = u.id " +
                        "ORDER BY p.id DESC";

        return jdbcTemplate.queryForList(sql);
    }

    // Cập nhật trạng thái sản phẩm
    @PutMapping("/{id}/status")
    public Map<String, Object> updateProductStatus(
            @PathVariable int id,
            @RequestBody Map<String, String> request) {

        String status = request.get("status");

        if (status == null ||
                !status.matches("AVAILABLE|HIDDEN")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái không hợp lệ"
            );
        }

        List<Map<String, Object>> products =
                jdbcTemplate.queryForList(
                        "SELECT id, status FROM products WHERE id = ?",
                        id
                );

        if (products.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm"
            );
        }

        String currentStatus =
                String.valueOf(products.get(0).get("status"));

        if ("SOLD".equalsIgnoreCase(currentStatus)
                || "RESERVED".equalsIgnoreCase(currentStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể thay đổi trạng thái sản phẩm đã bán hoặc đã đặt trước"
            );
        }

        jdbcTemplate.update(
                "UPDATE products SET status = ? WHERE id = ?",
                status, id
        );

        return Map.of(
                "success", true,
                "message", "Cập nhật trạng thái thành công",
                "id", id,
                "status", status
        );
    }

    // Xóa sản phẩm
    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, Object> deleteProduct(
            @PathVariable int id) {

        List<Map<String, Object>> products =
                jdbcTemplate.queryForList(
                        "SELECT id FROM products WHERE id = ?",
                        id
                );

        if (products.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm"
            );
        }

        // Không xóa sản phẩm đã có trong đơn hàng
        Integer orderCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM order_items WHERE product_id = ?",
                Integer.class,
                id
        );

        if (orderCount != null && orderCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể xóa sản phẩm đã phát sinh đơn hàng"
            );
        }

        // Không xóa sản phẩm đã có đánh giá
        Integer reviewCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reviews WHERE product_id = ?",
                Integer.class,
                id
        );

        if (reviewCount != null && reviewCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể xóa sản phẩm đã có đánh giá"
            );
        }

        // Xóa các dữ liệu phụ thuộc
        jdbcTemplate.update(
                "DELETE FROM favorites WHERE product_id = ?",
                id
        );

        jdbcTemplate.update(
                "DELETE FROM product_images WHERE product_id = ?",
                id
        );

        // Xóa sản phẩm
        jdbcTemplate.update(
                "DELETE FROM products WHERE id = ?",
                id
        );

        return Map.of(
                "success", true,
                "message", "Xóa sản phẩm thành công",
                "id", id
        );
    }
}
