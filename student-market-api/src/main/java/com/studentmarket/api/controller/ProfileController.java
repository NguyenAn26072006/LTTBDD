
package com.studentmarket.api.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final JdbcTemplate jdbcTemplate;

    public ProfileController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/{userId}")
    public Map<String, Object> getProfile(@PathVariable int userId) {

        String sql = """
            SELECT
                u.id,
                u.full_name,
                u.email,
                u.phone,
                u.university,
                u.avatar_url,
                a.id AS address_id,
                a.recipient_name,
                a.phone AS address_phone,
                a.address_detail
            FROM users u
            LEFT JOIN addresses a
                ON a.id = (
                    SELECT MAX(id)
                    FROM addresses
                    WHERE user_id = u.id
                )
            WHERE u.id = ?
            """;

        List<Map<String, Object>> result =
                jdbcTemplate.queryForList(sql, userId);

        if (result.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy tài khoản"
            );
        }

        return result.get(0);
    }

    @PutMapping("/{userId}")
    public Map<String, Object> updateProfile(
            @PathVariable int userId,
            @RequestBody UpdateProfileRequest request) {

        if (request.fullName == null ||
                request.fullName.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Họ tên không được để trống"
            );
        }

        String sql = """
            UPDATE users
            SET full_name = ?,
                phone = ?,
                university = ?
            WHERE id = ?
            """;

        int updated = jdbcTemplate.update(
                sql,
                request.fullName.trim(),
                request.phone,
                request.university,
                userId
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy tài khoản"
            );
        }

        return Map.of(
                "success", true,
                "message", "Cập nhật hồ sơ thành công"
        );
    }

    public static class UpdateProfileRequest {
        public String fullName;
        public String phone;
        public String university;
    }

}
