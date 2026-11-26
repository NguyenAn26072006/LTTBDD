
package com.studentmarket.api.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
@CrossOrigin
public class AddressesController {

    private final JdbcTemplate jdbcTemplate;

    public AddressesController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Lấy danh sách địa chỉ của người dùng
    @GetMapping("/user/{userId}")
    public List<Map<String, Object>> getUserAddresses(
            @PathVariable int userId) {

        String sql =
                "SELECT id, user_id, recipient_name, " +
                        "phone, address_detail " +
                        "FROM addresses " +
                        "WHERE user_id = ? " +
                        "ORDER BY id DESC";

        return jdbcTemplate.queryForList(sql, userId);
    }
}
