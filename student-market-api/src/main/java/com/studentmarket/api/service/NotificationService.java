
package com.studentmarket.api.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final JdbcTemplate jdbcTemplate;

    public NotificationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Lấy danh sách thông báo của người dùng
    public List<Map<String, Object>> getNotifications(int userId) {

        String sql = """
                SELECT id, user_id, title, content,
                       type, is_read, created_at
                FROM notifications
                WHERE user_id = ?
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.queryForList(sql, userId);
    }

    // Đếm thông báo chưa đọc
    public int getUnreadCount(int userId) {

        String sql = """
                SELECT COUNT(*)
                FROM notifications
                WHERE user_id = ? AND is_read = 0
                """;

        Integer count = jdbcTemplate.queryForObject(
                sql, Integer.class, userId
        );

        return count != null ? count : 0;
    }

    // Đánh dấu một thông báo đã đọc
    public int markAsRead(int notificationId, int userId) {

        String sql = """
                UPDATE notifications
                SET is_read = 1
                WHERE id = ? AND user_id = ?
                """;

        return jdbcTemplate.update(sql, notificationId, userId);
    }

    // Đánh dấu tất cả thông báo đã đọc
    public int markAllAsRead(int userId) {

        String sql = """
                UPDATE notifications
                SET is_read = 1
                WHERE user_id = ? AND is_read = 0
                """;

        return jdbcTemplate.update(sql, userId);
    }
    // Tạo thông báo mới
    public int createNotification(
            int userId,
            String title,
            String content,
            String type
    ) {
        String sql = """
            INSERT INTO notifications
            (user_id, title, content, type, is_read)
            VALUES (?, ?, ?, ?, 0)
            """;

        return jdbcTemplate.update(
                sql,
                userId,
                title,
                content,
                type
        );
    }
}
