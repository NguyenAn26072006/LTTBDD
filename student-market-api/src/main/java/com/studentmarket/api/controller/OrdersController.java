
package com.studentmarket.api.controller;

import com.studentmarket.api.service.NotificationService;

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
    private final NotificationService notificationService;

    public OrdersController(
            JdbcTemplate jdbcTemplate,
            NotificationService notificationService) {

        this.jdbcTemplate = jdbcTemplate;
        this.notificationService = notificationService;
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

        if (!deliveryMethod.equals("SHIPPING")
                && !deliveryMethod.equals("MEETUP")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phương thức giao hàng không hợp lệ");
        }

        if (!paymentMethod.equals("COD")
                && !paymentMethod.equals("VNPAY")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phương thức thanh toán không hợp lệ");
        }

        Integer userCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class,
                buyerId);

        if (userCount == null || userCount == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy người mua");
        }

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

        Integer addressId = null;
        String meetupLocation = null;

        if (deliveryMethod.equals("SHIPPING")) {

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

                jdbcTemplate.update(
                        "INSERT INTO addresses " +
                                "(user_id, recipient_name, phone, address_detail) " +
                                "VALUES (?, ?, ?, ?)",
                        buyerId,
                        recipientName,
                        phone,
                        addressDetail
                );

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

        double shippingFee = 0;
        double totalAmount = price + shippingFee;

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

        Integer orderId = jdbcTemplate.queryForObject(
                "SELECT last_insert_rowid()",
                Integer.class);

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

        jdbcTemplate.update(
                "INSERT INTO payments " +
                        "(order_id, method, amount, payment_status) " +
                        "VALUES (?, ?, ?, ?)",
                orderId,
                paymentMethod,
                totalAmount,
                "UNPAID"
        );

        jdbcTemplate.update(
                "UPDATE products SET status = 'RESERVED' WHERE id = ?",
                productId
        );

        // Thông báo cho người bán khi có đơn hàng mới
        notificationService.createNotification(
                sellerId,
                "Bạn có đơn hàng mới",
                "Bạn vừa nhận được đơn hàng #" + orderId
                        + " cho sản phẩm " + productName,
                "ORDER:" + orderId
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

        List<String> validStatuses = List.of(
                "CONFIRMED",
                "PREPARING",
                "SHIPPING",
                "READY_FOR_PICKUP",
                "CANCELLED"
        );

        if (!validStatuses.contains(newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái đơn hàng không hợp lệ");
        }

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

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể chuyển từ " + currentStatus
                            + " sang " + newStatus);
        }

        jdbcTemplate.update(
                "UPDATE orders SET order_status = ? WHERE id = ?",
                newStatus,
                orderId
        );

        // Nếu người bán hủy đơn, trả sản phẩm về AVAILABLE
        if (newStatus.equals("CANCELLED")) {

            jdbcTemplate.update(
                    "UPDATE products SET status = 'AVAILABLE' " +
                            "WHERE id IN (" +
                            "SELECT product_id FROM order_items WHERE order_id = ?" +
                            ") AND status = 'RESERVED'",
                    orderId
            );
        }

        // Gửi thông báo cho người mua
        int buyerId = ((Number) order.get("buyer_id")).intValue();

        String notificationTitle;
        String notificationContent;

        switch (newStatus) {
            case "CONFIRMED":
                notificationTitle = "Đơn hàng đã được xác nhận";
                notificationContent =
                        "Người bán đã xác nhận đơn hàng #" + orderId;
                break;

            case "PREPARING":
                notificationTitle = "Đơn hàng đang được chuẩn bị";
                notificationContent =
                        "Người bán đang chuẩn bị đơn hàng #" + orderId;
                break;

            case "SHIPPING":
                notificationTitle = "Đơn hàng đang được giao";
                notificationContent =
                        "Đơn hàng #" + orderId + " đang trên đường giao đến bạn";
                break;

            case "READY_FOR_PICKUP":
                notificationTitle = "Sản phẩm đã sẵn sàng";
                notificationContent =
                        "Bạn có thể đến nhận sản phẩm của đơn hàng #" + orderId;
                break;

            case "CANCELLED":
                notificationTitle = "Đơn hàng đã bị hủy";
                notificationContent =
                        "Người bán đã hủy đơn hàng #" + orderId;
                break;

            default:
                notificationTitle = "Cập nhật đơn hàng";
                notificationContent =
                        "Đơn hàng #" + orderId + " đã được cập nhật";
                break;
        }

        notificationService.createNotification(
                buyerId,
                notificationTitle,
                notificationContent,
                "ORDER:" + orderId
        );

        return Map.of(
                "success", true,
                "message", "Cập nhật trạng thái đơn hàng thành công",
                "orderId", orderId,
                "oldStatus", currentStatus,
                "newStatus", newStatus
        );
    }

    // Người mua xác nhận đã nhận hàng
    @PutMapping("/{orderId}/received")
    @Transactional
    public Map<String, Object> confirmOrderReceived(
            @PathVariable int orderId,
            @RequestBody Map<String, Object> body) {

        if (body.get("buyerId") == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Thiếu thông tin người mua");
        }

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
                    "Không tìm thấy đơn hàng hoặc bạn không phải người mua");
        }

        String currentStatus =
                String.valueOf(orders.get(0).get("order_status"));

        if (!currentStatus.equals("SHIPPING")
                && !currentStatus.equals("READY_FOR_PICKUP")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Đơn hàng chưa ở trạng thái có thể xác nhận nhận hàng");
        }

        int updated = jdbcTemplate.update(
                "UPDATE orders SET order_status = 'COMPLETED' " +
                        "WHERE id = ? AND buyer_id = ? " +
                        "AND order_status IN ('SHIPPING', 'READY_FOR_PICKUP')",
                orderId,
                buyerId
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái đơn hàng đã thay đổi");
        }

        jdbcTemplate.update(
                "UPDATE products SET status = 'SOLD' " +
                        "WHERE id IN (" +
                        "SELECT product_id FROM order_items WHERE order_id = ?" +
                        ")",
                orderId
        );

        // Thông báo cho người bán
        int sellerId = ((Number) orders.get(0).get("seller_id")).intValue();

        notificationService.createNotification(
                sellerId,
                "Đơn hàng đã hoàn thành",
                "Người mua đã xác nhận nhận hàng cho đơn hàng #" + orderId,
                "ORDER:" + orderId
        );

        return Map.of(
                "success", true,
                "message", "Xác nhận đã nhận hàng thành công",
                "orderId", orderId,
                "orderStatus", "COMPLETED"
        );
    }

    // Người mua hủy đơn hàng
    @PutMapping("/{orderId}/cancel")
    @Transactional
    public Map<String, Object> cancelOrder(
            @PathVariable int orderId,
            @RequestBody Map<String, Object> body) {

        if (body.get("buyerId") == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Thiếu thông tin người mua");
        }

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
                    "Không tìm thấy đơn hàng hoặc bạn không phải người mua");
        }

        Map<String, Object> order = orders.get(0);

        String currentStatus =
                String.valueOf(order.get("order_status"));

        // Người mua được hủy khi đơn còn ở 3 trạng thái này
        List<String> cancellableStatuses = List.of(
                "PENDING",
                "CONFIRMED",
                "PREPARING"
        );

        if (!cancellableStatuses.contains(currentStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể hủy đơn hàng ở trạng thái " + currentStatus);
        }

        int updated = jdbcTemplate.update(
                "UPDATE orders SET order_status = 'CANCELLED' " +
                        "WHERE id = ? AND buyer_id = ? " +
                        "AND order_status IN ('PENDING', 'CONFIRMED', 'PREPARING')",
                orderId,
                buyerId
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Đơn hàng đã thay đổi trạng thái, không thể hủy");
        }

        // Trả sản phẩm về trạng thái AVAILABLE
        jdbcTemplate.update(
                "UPDATE products SET status = 'AVAILABLE' " +
                        "WHERE id IN (" +
                        "SELECT product_id FROM order_items WHERE order_id = ?" +
                        ") AND status = 'RESERVED'",
                orderId
        );

        // Thông báo cho người bán khi người mua hủy
        int sellerId = ((Number) order.get("seller_id")).intValue();

        notificationService.createNotification(
                sellerId,
                "Người mua đã hủy đơn hàng",
                "Người mua đã hủy đơn hàng #" + orderId,
                "ORDER:" + orderId
        );

        return Map.of(
                "success", true,
                "message", "Hủy đơn hàng thành công",
                "orderId", orderId,
                "oldStatus", currentStatus,
                "orderStatus", "CANCELLED"
        );
    }
}
