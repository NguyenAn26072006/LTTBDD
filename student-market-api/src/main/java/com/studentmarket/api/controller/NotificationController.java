
package com.studentmarket.api.controller;

import com.studentmarket.api.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Lấy danh sách thông báo
    @GetMapping("/{userId}")
    public ResponseEntity<List<Map<String, Object>>> getNotifications(
            @PathVariable int userId) {

        return ResponseEntity.ok(
                notificationService.getNotifications(userId)
        );
    }

    // Đếm thông báo chưa đọc
    @GetMapping("/{userId}/unread-count")
    public ResponseEntity<Map<String, Integer>> getUnreadCount(
            @PathVariable int userId) {

        int count = notificationService.getUnreadCount(userId);

        return ResponseEntity.ok(
                Map.of("unreadCount", count)
        );
    }

    // Tạo thông báo mới
    @PostMapping
    public ResponseEntity<Map<String, Object>> createNotification(
            @RequestBody Map<String, Object> body) {

        int userId = Integer.parseInt(
                String.valueOf(body.get("userId"))
        );

        String title = String.valueOf(body.get("title"));
        String content = String.valueOf(body.get("content"));
        String type = String.valueOf(body.get("type"));

        int inserted = notificationService.createNotification(
                userId, title, content, type
        );

        return ResponseEntity.ok(
                Map.of("success", inserted > 0)
        );
    }

    // Đánh dấu một thông báo đã đọc
    @PutMapping("/{userId}/{notificationId}/read")
    public ResponseEntity<Map<String, Object>> markAsRead(
            @PathVariable int userId,
            @PathVariable int notificationId) {

        int updated = notificationService.markAsRead(
                notificationId, userId
        );

        if (updated == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                Map.of("success", true, "message", "Đã đánh dấu đã đọc")
        );
    }

    // Đánh dấu tất cả đã đọc
    @PutMapping("/{userId}/read-all")
    public ResponseEntity<Map<String, Object>> markAllAsRead(
            @PathVariable int userId) {

        int updated = notificationService.markAllAsRead(userId);

        return ResponseEntity.ok(
                Map.of("success", true, "updated", updated)
        );
    }
}
