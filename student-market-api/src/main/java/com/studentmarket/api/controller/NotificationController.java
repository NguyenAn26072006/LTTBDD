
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
