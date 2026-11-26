
package com.studentmarket.api.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/products")
public class ProductsController {

    private final JdbcTemplate jdbcTemplate;

    public ProductsController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // LẤY DANH SÁCH SẢN PHẨM ĐANG BÁN
    @GetMapping
    public List<Map<String, Object>> getAllProducts() {

        String sql = """
                SELECT *
                FROM products
                WHERE status = 'AVAILABLE'
                ORDER BY id DESC
                """;

        return jdbcTemplate.queryForList(sql);
    }

    // LẤY CHI TIẾT SẢN PHẨM
    @GetMapping("/{id}")
    public Map<String, Object> getProductById(
            @PathVariable int id) {

        String sql = """
                SELECT *
                FROM products
                WHERE id = ?
                """;

        List<Map<String, Object>> result =
                jdbcTemplate.queryForList(sql, id);

        if (result.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm"
            );
        }

        return result.get(0);
    }

    // LỌC SẢN PHẨM THEO DANH MỤC
    @GetMapping("/category/{categoryId}")
    public List<Map<String, Object>> getProductsByCategory(
            @PathVariable int categoryId) {

        String sql = """
                SELECT *
                FROM products
                WHERE category_id = ?
                AND status = 'AVAILABLE'
                ORDER BY id DESC
                """;

        return jdbcTemplate.queryForList(sql, categoryId);
    }

    // TÌM KIẾM SẢN PHẨM
    @GetMapping("/search")
    public List<Map<String, Object>> searchProducts(
            @RequestParam String keyword) {

        String sql = """
                SELECT *
                FROM products
                WHERE status = 'AVAILABLE'
                AND (name LIKE ? OR description LIKE ?)
                ORDER BY id DESC
                """;

        String searchKeyword = "%" + keyword + "%";

        return jdbcTemplate.queryForList(
                sql, searchKeyword, searchKeyword);
    }

    // LẤY THÔNG TIN NGƯỜI BÁN
    @GetMapping("/{id}/seller")
    public Map<String, Object> getProductSeller(
            @PathVariable int id) {

        String sql = """
                SELECT
                    u.id,
                    u.full_name,
                    u.phone,
                    u.university,
                    u.avatar_url,
                    u.created_at
                FROM products p
                JOIN users u ON p.seller_id = u.id
                WHERE p.id = ?
                """;

        List<Map<String, Object>> result =
                jdbcTemplate.queryForList(sql, id);

        if (result.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy thông tin người bán"
            );
        }

        return result.get(0);
    }

    // LẤY TẤT CẢ TIN ĐĂNG CỦA NGƯỜI BÁN
    @GetMapping("/seller/{sellerId}")
    public List<Map<String, Object>> getSellerProducts(
            @PathVariable int sellerId) {

        String sql = """
                SELECT *
                FROM products
                WHERE seller_id = ?
                ORDER BY id DESC
                """;

        return jdbcTemplate.queryForList(sql, sellerId);
    }

    // ĐĂNG SẢN PHẨM HOẶC LƯU NHÁP
    @PostMapping
    @Transactional
    public Map<String, Object> createProduct(
            @RequestBody Map<String, Object> body) {

        try {
            int sellerId = Integer.parseInt(
                    String.valueOf(body.get("sellerId")));

            int categoryId = Integer.parseInt(
                    String.valueOf(body.get("categoryId")));

            String name = String.valueOf(body.get("name"));

            String description = body.get("description") == null
                    ? ""
                    : String.valueOf(body.get("description"));

            double price = Double.parseDouble(
                    String.valueOf(body.get("price")));

            String productCondition = String.valueOf(
                    body.get("productCondition"));

            String status = body.get("status") == null
                    ? "AVAILABLE"
                    : String.valueOf(body.get("status"));

            validateProduct(name, price, categoryId);

            if (!status.equals("AVAILABLE")
                    && !status.equals("HIDDEN")) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trạng thái sản phẩm không hợp lệ");
            }

            checkSellerAndCategory(sellerId, categoryId);

            jdbcTemplate.update(
                    """
                    INSERT INTO products (
                        seller_id,
                        category_id,
                        name,
                        description,
                        price,
                        product_condition,
                        status
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    sellerId,
                    categoryId,
                    name.trim(),
                    description,
                    price,
                    productCondition,
                    status
            );

            Integer productId = jdbcTemplate.queryForObject(
                    "SELECT last_insert_rowid()",
                    Integer.class);

            Map<String, Object> result = new HashMap<>();

            result.put("success", true);
            result.put("message",
                    status.equals("AVAILABLE")
                            ? "Đăng sản phẩm thành công"
                            : "Lưu nháp thành công");

            result.put("productId", productId);
            result.put("status", status);

            return result;

        } catch (NumberFormatException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Dữ liệu sản phẩm không hợp lệ");
        }
    }

    // SỬA THÔNG TIN SẢN PHẨM
    @PutMapping("/{id}")
    @Transactional
    public Map<String, Object> updateProduct(
            @PathVariable int id,
            @RequestBody Map<String, Object> body) {

        try {
            int sellerId = Integer.parseInt(
                    String.valueOf(body.get("sellerId")));

            int categoryId = Integer.parseInt(
                    String.valueOf(body.get("categoryId")));

            String name = String.valueOf(body.get("name"));

            String description = body.get("description") == null
                    ? ""
                    : String.valueOf(body.get("description"));

            double price = Double.parseDouble(
                    String.valueOf(body.get("price")));

            String productCondition = String.valueOf(
                    body.get("productCondition"));

            validateProduct(name, price, categoryId);
            checkSellerAndCategory(sellerId, categoryId);

            // KIỂM TRA QUYỀN SỞ HỮU
            Integer productExists = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM products
                    WHERE id = ? AND seller_id = ?
                    """,
                    Integer.class,
                    id,
                    sellerId
            );

            if (productExists == null || productExists == 0) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm của bạn");
            }

            // KHÔNG CHO SỬA SẢN PHẨM ĐÃ BÁN
            Integer soldCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM products
                    WHERE id = ? AND status = 'SOLD'
                    """,
                    Integer.class,
                    id
            );

            if (soldCount != null && soldCount > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Không thể sửa sản phẩm đã bán");
            }

            jdbcTemplate.update(
                    """
                    UPDATE products
                    SET category_id = ?,
                        name = ?,
                        description = ?,
                        price = ?,
                        product_condition = ?,
                        updated_at = CURRENT_TIMESTAMP
                    WHERE id = ? AND seller_id = ?
                    """,
                    categoryId,
                    name.trim(),
                    description,
                    price,
                    productCondition,
                    id,
                    sellerId
            );

            Map<String, Object> result = new HashMap<>();

            result.put("success", true);
            result.put("message", "Cập nhật sản phẩm thành công");
            result.put("productId", id);

            return result;

        } catch (NumberFormatException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Dữ liệu sản phẩm không hợp lệ");
        }
    }

    // XÓA SẢN PHẨM
    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, Object> deleteProduct(
            @PathVariable int id,
            @RequestParam int sellerId) {

        // KIỂM TRA QUYỀN SỞ HỮU
        Integer productExists = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM products
                WHERE id = ? AND seller_id = ?
                """,
                Integer.class,
                id,
                sellerId
        );

        if (productExists == null || productExists == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm của bạn");
        }

        // KIỂM TRA SẢN PHẨM ĐÃ CÓ ĐƠN HÀNG CHƯA
        Integer orderCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM order_items
                WHERE product_id = ?
                """,
                Integer.class,
                id
        );

        if (orderCount != null && orderCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Sản phẩm đã có đơn hàng, không thể xóa");
        }

        // XÓA DỮ LIỆU LIÊN QUAN
        jdbcTemplate.update(
                "DELETE FROM product_images WHERE product_id = ?",
                id
        );

        jdbcTemplate.update(
                "DELETE FROM favorites WHERE product_id = ?",
                id
        );

        jdbcTemplate.update(
                "DELETE FROM reviews WHERE product_id = ?",
                id
        );

        // XÓA SẢN PHẨM
        jdbcTemplate.update(
                "DELETE FROM products WHERE id = ? AND seller_id = ?",
                id,
                sellerId
        );

        Map<String, Object> result = new HashMap<>();

        result.put("success", true);
        result.put("message", "Xóa sản phẩm thành công");
        result.put("productId", id);

        return result;
    }

    // KIỂM TRA THÔNG TIN SẢN PHẨM
    private void validateProduct(
            String name,
            double price,
            int categoryId) {

        if (name == null || name.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tên sản phẩm không được để trống");
        }

        if (!Double.isFinite(price) || price <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Giá sản phẩm phải lớn hơn 0");
        }

        if (categoryId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Danh mục không hợp lệ");
        }
    }

    // KIỂM TRA NGƯỜI BÁN VÀ DANH MỤC
    private void checkSellerAndCategory(
            int sellerId,
            int categoryId) {

        Integer userExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class,
                sellerId
        );

        if (userExists == null || userExists == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Người bán không tồn tại");
        }

        Integer categoryExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories WHERE id = ?",
                Integer.class,
                categoryId
        );

        if (categoryExists == null || categoryExists == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Danh mục không tồn tại");
        }
    }
}
