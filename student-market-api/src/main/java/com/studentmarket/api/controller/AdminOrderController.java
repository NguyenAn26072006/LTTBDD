
package com.studentmarket.api.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final JdbcTemplate jdbcTemplate;

    public AdminOrderController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Admin lấy toàn bộ danh sách đơn hàng
    @GetMapping
    public List<Map<String, Object>> getAllOrders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {

        StringBuilder sql = new StringBuilder(
                "SELECT " +
                        "o.id AS order_id, " +
                        "o.buyer_id, " +
                        "u.full_name AS buyer_name, " +
                        "u.phone AS buyer_phone, " +
                        "o.seller_id, " +
                        "o.delivery_method, " +
                        "o.total_amount, " +
                        "o.shipping_fee, " +
                        "o.order_status, " +
                        "o.created_at, " +
                        "oi.product_id, " +
                        "oi.product_name, " +
                        "oi.unit_price, " +
                        "oi.quantity, " +
                        "p.method AS payment_method, " +
                        "p.payment_status " +
                        "FROM orders o " +
                        "JOIN users u ON o.buyer_id = u.id " +
                        "LEFT JOIN order_items oi ON o.id = oi.order_id " +
                        "LEFT JOIN payments p ON o.id = p.order_id " +
                        "WHERE 1 = 1 "
        );

        if (search != null && !search.trim().isEmpty()) {
            sql.append(
                    "AND (" +
                            "CAST(o.id AS TEXT) LIKE ? " +
                            "OR LOWER(u.full_name) LIKE LOWER(?)" +
                            ") "
            );
        }

        if (status != null
                && !status.trim().isEmpty()
                && !status.equalsIgnoreCase("ALL")) {
            sql.append("AND o.order_status = ? ");
        }

        sql.append("ORDER BY o.id DESC");

        if (search != null && !search.trim().isEmpty()
                && status != null
                && !status.trim().isEmpty()
                && !status.equalsIgnoreCase("ALL")) {

            String keyword = "%" + search.trim() + "%";

            return jdbcTemplate.queryForList(
                    sql.toString(),
                    keyword,
                    keyword,
                    status.toUpperCase()
            );

        } else if (search != null && !search.trim().isEmpty()) {

            String keyword = "%" + search.trim() + "%";

            return jdbcTemplate.queryForList(
                    sql.toString(),
                    keyword,
                    keyword
            );

        } else if (status != null
                && !status.trim().isEmpty()
                && !status.equalsIgnoreCase("ALL")) {

            return jdbcTemplate.queryForList(
                    sql.toString(),
                    status.toUpperCase()
            );
        }

        return jdbcTemplate.queryForList(sql.toString());
    }
}
