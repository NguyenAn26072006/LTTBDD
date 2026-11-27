
package com.studentmarket.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrdersController {

    private final JdbcTemplate jdbcTemplate;

    public OrdersController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // API tạo đơn hàng
    @PostMapping
    @Transactional
    public Map<String, Object> createOrder(
            @RequestBody Map<String, Object> body) {

        int buyerId = Integer.parseInt(
                String.valueOf(body.get("buyerId")));

        int productId = Integer.parseInt(
                String.valueOf(body.get("productId")));

        String deliveryMethod =
                String.valueOf(body.get("deliveryMethod")).toUpperCase();

        String paymentMethod =
                String.valueOf(body.get("paymentMethod")).toUpperCase();

        String note = body.get("note") == null
                ? null : String.valueOf(body.get("note")).trim();

        // Kiểm tra phương thức giao hàng
        if (!deliveryMethod.equals("SHIPPING")
                && !deliveryMethod.equals("MEETUP")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phương thức giao hàng không hợp lệ");
        }

        // Kiểm tra phương thức thanh toán
        if (!paymentMethod.equals("COD")
                && !paymentMethod.equals("VNPAY")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phương thức thanh toán không hợp lệ");
        }

        // Kiểm tra người mua
        Integer userCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class,
                buyerId);

        if (userCount == null || userCount == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy người mua");
        }

        // Lấy thông tin sản phẩm
        List<Map<String, Object>> products =
                jdbcTemplate.queryForList(
                        "SELECT id, seller_id, name, price, status " +
                                "FROM products WHERE id = ?",
                        productId);

        if (products.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm");
        }

        Map<String, Object> product = products.get(0);

        int sellerId = ((Number) product.get("seller_id")).intValue();
        String productName = String.valueOf(product.get("name"));
        double price = ((Number) product.get("price")).doubleValue();
        String status = String.valueOf(product.get("status"));

        if (!status.equals("AVAILABLE")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sản phẩm không còn khả dụng");
        }

        if (buyerId == sellerId) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bạn không thể tự mua sản phẩm của mình");
        }

        // Kiểm tra địa chỉ giao hàng
        Integer addressId = null;
        String meetupLocation = null;

        if (deliveryMethod.equals("SHIPPING")) {

            // Trường hợp cũ: người dùng chọn địa chỉ đã lưu
            if (body.get("addressId") != null) {

                addressId = Integer.parseInt(
                        String.valueOf(body.get("addressId")));

                Integer addressCount = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM addresses " +
                                "WHERE id = ? AND user_id = ?",
                        Integer.class,
                        addressId,
                        buyerId);

                if (addressCount == null || addressCount == 0) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Địa chỉ giao hàng không hợp lệ");
                }

            } else {
                // Trường hợp mới: người dùng tự nhập địa chỉ
                String recipientName = body.get("recipientName") == null
                        ? "" : String.valueOf(body.get("recipientName")).trim();

                String phone = body.get("phone") == null
                        ? "" : String.valueOf(body.get("phone")).trim();

                String addressDetail = body.get("addressDetail") == null
                        ? "" : String.valueOf(body.get("addressDetail")).trim();

                if (recipientName.isEmpty()
                        || phone.isEmpty()
                        || addressDetail.isEmpty()) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Vui lòng nhập đầy đủ thông tin nhận hàng");
                }

                // Lưu địa chỉ mới vào bảng addresses
                jdbcTemplate.update(
                        "INSERT INTO addresses " +
                                "(user_id, recipient_name, phone, address_detail) " +
                                "VALUES (?, ?, ?, ?)",
                        buyerId,
                        recipientName,
                        phone,
                        addressDetail
                );

                // Lấy ID địa chỉ vừa lưu
                addressId = jdbcTemplate.queryForObject(
                        "SELECT last_insert_rowid()",
                        Integer.class);
            }

        } else {

            if (body.get("meetupLocation") == null
                    || String.valueOf(body.get("meetupLocation"))
                    .trim().isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Vui lòng nhập địa điểm gặp mặt");
            }

            meetupLocation = String.valueOf(body.get("meetupLocation"));
        }
        // Tạm thời phí giao hàng bằng 0
        double shippingFee = 0;

        double totalAmount = price + shippingFee;

        // Tạo đơn hàng
        jdbcTemplate.update(
                "INSERT INTO orders " +
                        "(buyer_id, seller_id, delivery_address_id, " +
                        "meetup_location, delivery_method, total_amount, " +
                        "shipping_fee, order_status, note) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                buyerId,
                sellerId,
                addressId,
                meetupLocation,
                deliveryMethod,
                totalAmount,
                shippingFee,
                "PENDING",
                note
        );

        // Lấy mã đơn hàng vừa tạo
        Integer orderId = jdbcTemplate.queryForObject(
                "SELECT last_insert_rowid()",
                Integer.class);

        // Lưu chi tiết đơn hàng
        jdbcTemplate.update(
                "INSERT INTO order_items " +
                        "(order_id, product_id, product_name, unit_price, quantity) " +
                        "VALUES (?, ?, ?, ?, ?)",
                orderId,
                productId,
                productName,
                price,
                1
        );

        // Tạo thông tin thanh toán
        jdbcTemplate.update(
                "INSERT INTO payments " +
                        "(order_id, method, amount, payment_status) " +
                        "VALUES (?, ?, ?, ?)",
                orderId,
                paymentMethod,
                totalAmount,
                "UNPAID"
        );

        // Đánh dấu sản phẩm đang được giữ
        jdbcTemplate.update(
                "UPDATE products SET status = 'RESERVED' WHERE id = ?",
                productId
        );

        return Map.of(
                "success", true,
                "message", "Tạo đơn hàng thành công",
                "orderId", orderId,
                "totalAmount", totalAmount,
                "paymentMethod", paymentMethod,
                "orderStatus", "PENDING"
        );
    }

    // Lấy danh sách đơn hàng của người mua
    @GetMapping("/buyer/{buyerId}")
    public List<Map<String, Object>> getBuyerOrders(
            @PathVariable int buyerId) {

        String sql =
                "SELECT o.id AS order_id, " +
                        "o.buyer_id, o.seller_id, " +
                        "o.delivery_method, o.total_amount, " +
                        "o.order_status, o.created_at, " +
                        "oi.product_id, oi.product_name, " +
                        "oi.unit_price, oi.quantity, " +
                        "p.method AS payment_method, " +
                        "p.payment_status " +
                        "FROM orders o " +
                        "JOIN order_items oi ON o.id = oi.order_id " +
                        "LEFT JOIN payments p ON o.id = p.order_id " +
                        "WHERE o.buyer_id = ? " +
                        "ORDER BY o.id DESC";

        return jdbcTemplate.queryForList(sql, buyerId);
    }

    // Lấy danh sách đơn hàng của người bán
    @GetMapping("/seller/{sellerId}")
    public List<Map<String, Object>> getSellerOrders(
            @PathVariable int sellerId) {

        String sql =
                "SELECT o.id AS order_id, " +
                        "o.buyer_id, o.seller_id, " +
                        "o.delivery_method, o.total_amount, " +
                        "o.order_status, o.created_at, " +
                        "oi.product_id, oi.product_name, " +
                        "oi.unit_price, oi.quantity, " +
                        "p.method AS payment_method, " +
                        "p.payment_status " +
                        "FROM orders o " +
                        "JOIN order_items oi ON o.id = oi.order_id " +
                        "LEFT JOIN payments p ON o.id = p.order_id " +
                        "WHERE o.seller_id = ? " +
                        "ORDER BY o.id DESC";

        return jdbcTemplate.queryForList(sql, sellerId);
    }

    // Lấy chi tiết một đơn hàng
    @GetMapping("/{orderId}")
    public Map<String, Object> getOrderDetail(
            @PathVariable int orderId) {

        String sql =
                "SELECT " +
                        "o.id AS order_id, " +
                        "o.buyer_id, o.seller_id, " +
                        "o.delivery_method, o.meetup_location, " +
                        "o.total_amount, o.shipping_fee, " +
                        "o.order_status, o.note, o.created_at, " +

                        "oi.product_id, oi.product_name, " +
                        "oi.unit_price, oi.quantity, " +

                        "pr.image_url, " +

                        "a.recipient_name AS shipping_receiver, " +
                        "a.phone AS shipping_phone, " +
                        "a.address_detail AS shipping_address, " +

                        "u.full_name AS buyer_name, " +
                        "u.phone AS buyer_phone, " +

                        "p.method AS payment_method, " +
                        "p.payment_status, " +
                        "p.transaction_code, p.paid_at " +

                        "FROM orders o " +
                        "JOIN order_items oi ON o.id = oi.order_id " +
                        "LEFT JOIN products pr ON oi.product_id = pr.id " +
                        "LEFT JOIN addresses a ON o.delivery_address_id = a.id " +
                        "JOIN users u ON o.buyer_id = u.id " +
                        "LEFT JOIN payments p ON o.id = p.order_id " +
                        "WHERE o.id = ?";

        List<Map<String, Object>> results =
                jdbcTemplate.queryForList(sql, orderId);

        if (results.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy đơn hàng");
        }

        return results.get(0);
    }

    // Người bán cập nhật trạng thái đơn hàng
    @PutMapping("/{orderId}/status")
    @Transactional
    public Map<String, Object> updateOrderStatus(
            @PathVariable int orderId,
            @RequestBody Map<String, Object> body) {

        int sellerId = Integer.parseInt(
                String.valueOf(body.get("sellerId")));

        String newStatus = String.valueOf(
                body.get("status")).toUpperCase();

        // Kiểm tra trạng thái hợp lệ
        List<String> validStatuses = List.of(
                "CONFIRMED",
                "PREPARING",
                "SHIPPING",
                "READY_FOR_PICKUP",
                "COMPLETED",
                "CANCELLED"
        );

        if (!validStatuses.contains(newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái đơn hàng không hợp lệ");
        }

        // Lấy thông tin đơn hàng
        List<Map<String, Object>> orders =
                jdbcTemplate.queryForList(
                        "SELECT * FROM orders WHERE id = ? AND seller_id = ?",
                        orderId,
                        sellerId
                );

        if (orders.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy đơn hàng hoặc bạn không phải người bán");
        }

        Map<String, Object> order = orders.get(0);

        String currentStatus =
                String.valueOf(order.get("order_status"));

        String deliveryMethod =
                String.valueOf(order.get("delivery_method"));

        // Kiểm tra quy trình chuyển trạng thái
        boolean validTransition = false;

        if (currentStatus.equals("PENDING")
                && (newStatus.equals("CONFIRMED")
                || newStatus.equals("CANCELLED"))) {
            validTransition = true;
        }

        if (currentStatus.equals("CONFIRMED")
                && newStatus.equals("PREPARING")) {
            validTransition = true;
        }

        if (currentStatus.equals("PREPARING")) {
            if (deliveryMethod.equals("SHIPPING")
                    && newStatus.equals("SHIPPING")) {
                validTransition = true;
            }

            if (deliveryMethod.equals("MEETUP")
                    && newStatus.equals("READY_FOR_PICKUP")) {
                validTransition = true;
            }
        }

        if ((currentStatus.equals("SHIPPING")
                || currentStatus.equals("READY_FOR_PICKUP"))
                && newStatus.equals("COMPLETED")) {
            validTransition = true;
        }

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể chuyển từ " + currentStatus
                            + " sang " + newStatus);
        }

        // Cập nhật trạng thái đơn hàng
        jdbcTemplate.update(
                "UPDATE orders SET order_status = ? WHERE id = ?",
                newStatus,
                orderId
        );

        // Nếu đơn bị hủy, trả sản phẩm về trạng thái AVAILABLE
        if (newStatus.equals("CANCELLED")) {

            jdbcTemplate.update(
                    "UPDATE products SET status = 'AVAILABLE' " +
                            "WHERE id IN (" +
                            "SELECT product_id FROM order_items WHERE order_id = ?" +
                            ") AND status = 'RESERVED'",
                    orderId
            );
        }

        // Nếu đơn hoàn thành, chuyển sản phẩm thành SOLD
        if (newStatus.equals("COMPLETED")) {

            jdbcTemplate.update(
                    "UPDATE products SET status = 'SOLD' " +
                            "WHERE id IN (" +
                            "SELECT product_id FROM order_items WHERE order_id = ?" +
                            ")",
                    orderId
            );
        }

        return Map.of(
                "success", true,
                "message", "Cập nhật trạng thái đơn hàng thành công",
                "orderId", orderId,
                "oldStatus", currentStatus,
                "newStatus", newStatus
        );
    }

    // Người mua hủy đơn hàng khi đơn còn PENDING
    @PutMapping("/{orderId}/cancel")
    @Transactional
    public Map<String, Object> cancelOrder(
            @PathVariable int orderId,
            @RequestBody Map<String, Object> body) {

        int buyerId = Integer.parseInt(
                String.valueOf(body.get("buyerId")));

        List<Map<String, Object>> orders =
                jdbcTemplate.queryForList(
                        "SELECT * FROM orders WHERE id = ? AND buyer_id = ?",
                        orderId,
                        buyerId
                );

        if (orders.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy đơn hàng");
        }

        String currentStatus =
                String.valueOf(orders.get(0).get("order_status"));

        if (!currentStatus.equals("PENDING")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chỉ có thể hủy đơn hàng đang chờ xác nhận");
        }

        jdbcTemplate.update(
                "UPDATE orders SET order_status = 'CANCELLED' WHERE id = ?",
                orderId
        );

        jdbcTemplate.update(
                "UPDATE products SET status = 'AVAILABLE' " +
                        "WHERE id IN (" +
                        "SELECT product_id FROM order_items WHERE order_id = ?" +
                        ") AND status = 'RESERVED'",
                orderId
        );

        return Map.of(
                "success", true,
                "message", "Hủy đơn hàng thành công",
                "orderId", orderId,
                "orderStatus", "CANCELLED"
        );
    }

}
