
package com.studentmarket.api.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
public class UserController {

    private final JdbcTemplate jdbcTemplate;

    public UserController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ================= DANH SÁCH NGƯỜI DÙNG =================

    @GetMapping
    public List<Map<String, Object>> getUsers(
            @RequestParam(required = false) String search) {

        String sql =
                "SELECT id, full_name, email, phone, university, " +
                        "avatar_url, role, account_status, created_at " +
                        "FROM users ";

        if (search != null && !search.trim().isEmpty()) {
            sql += "WHERE LOWER(full_name) LIKE LOWER(?) " +
                    "OR LOWER(email) LIKE LOWER(?) ";

            String keyword = "%" + search.trim() + "%";

            sql += "ORDER BY created_at DESC";

            return jdbcTemplate.queryForList(
                    sql, keyword, keyword
            );
        }

        sql += "ORDER BY created_at DESC";

        return jdbcTemplate.queryForList(sql);
    }

    // ================= KHÓA / MỞ KHÓA =================

    @PutMapping("/{id}/status")
    public Map<String, Object> updateUserStatus(
            @PathVariable int id,
            @RequestBody Map<String, String> request) {

        String status = request.get("account_status");

        if (status == null ||
                !status.matches("ACTIVE|PENDING|LOCKED")) {
            throw new IllegalArgumentException(
                    "Trạng thái không hợp lệ"
            );
        }

        int updated = jdbcTemplate.update(
                "UPDATE users SET account_status = ? WHERE id = ?",
                status, id
        );

        if (updated == 0) {
            throw new RuntimeException(
                    "Không tìm thấy người dùng"
            );
        }

        return Map.of(
                "success", true,
                "message", "Cập nhật trạng thái thành công",
                "account_status", status
        );
    }

    // ================= THỐNG KÊ NGƯỜI DÙNG =================

    @GetMapping("/summary")
    public Map<String, Object> getUserSummary() {

        Map<String, Object> result = new HashMap<>();

        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users",
                Integer.class
        );

        Integer active = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE account_status = 'ACTIVE'",
                Integer.class
        );

        Integer pending = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE account_status = 'PENDING'",
                Integer.class
        );

        Integer locked = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE account_status = 'LOCKED'",
                Integer.class
        );

        result.put("total", total);
        result.put("active", active);
        result.put("pending", pending);
        result.put("locked", locked);

        return result;
    }

    // ================= CHỈNH SỬA NGƯỜI DÙNG =================

    @PutMapping("/{id}")
    public Map<String, Object> updateUser(
            @PathVariable int id,
            @RequestBody Map<String, String> request) {

        String fullName = request.get("full_name");
        String email = request.get("email");
        String phone = request.get("phone");
        String role = request.get("role");

        if (fullName == null || fullName.trim().isEmpty()
                || email == null || email.trim().isEmpty()
                || role == null) {

            throw new IllegalArgumentException(
                    "Vui lòng nhập đầy đủ thông tin"
            );
        }

        fullName = fullName.trim();
        email = email.trim().toLowerCase();
        phone = phone == null ? "" : phone.trim();
        role = role.trim().toUpperCase();

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException(
                    "Email không hợp lệ"
            );
        }

        if (!role.equals("USER") && !role.equals("ADMIN")) {
            throw new IllegalArgumentException(
                    "Vai trò không hợp lệ"
            );
        }

        // Kiểm tra người dùng có tồn tại không
        Integer userCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class,
                id
        );

        if (userCount == null || userCount == 0) {
            throw new RuntimeException(
                    "Không tìm thấy người dùng"
            );
        }

        // Kiểm tra email đã được tài khoản khác sử dụng chưa
        Integer emailCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users " +
                        "WHERE LOWER(email) = ? AND id != ?",
                Integer.class,
                email,
                id
        );

        if (emailCount != null && emailCount > 0) {
            throw new IllegalArgumentException(
                    "Email đã được tài khoản khác sử dụng"
            );
        }

        // Cập nhật SQLite
        jdbcTemplate.update(
                "UPDATE users SET " +
                        "full_name = ?, " +
                        "email = ?, " +
                        "phone = ?, " +
                        "role = ? " +
                        "WHERE id = ?",
                fullName,
                email,
                phone,
                role,
                id
        );

        Map<String, Object> result = new HashMap<>();

        result.put("success", true);
        result.put("message", "Cập nhật người dùng thành công");
        result.put("id", id);
        result.put("full_name", fullName);
        result.put("email", email);
        result.put("phone", phone);
        result.put("role", role);

        return result;
    }
}
