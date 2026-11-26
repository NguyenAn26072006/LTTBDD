
package com.studentmarket.api.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductImageController {

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.upload.dir}")
    private String uploadDir;

    public ProductImageController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostMapping("/{id}/image")
    public Map<String, Object> uploadProductImage(
            @PathVariable int id,
            @RequestParam("file") MultipartFile file) {

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = ?",
                Integer.class, id);

        if (count == null || count == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
        }

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Vui lòng chọn ảnh");
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Ảnh không được vượt quá 10MB");
        }

        String contentType = file.getContentType();

        if (contentType == null || !contentType.startsWith("image/")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "File tải lên phải là hình ảnh");
        }

        try {
            Path directory = Paths.get(uploadDir)
                    .toAbsolutePath().normalize();

            Files.createDirectories(directory);

            String originalName = file.getOriginalFilename();
            String extension = "";

            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(
                        originalName.lastIndexOf(".")).toLowerCase();
            }

            if (!extension.matches("\\.(jpg|jpeg|png|webp|gif)")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Chỉ chấp nhận JPG, JPEG, PNG, WEBP hoặc GIF");
            }

            String fileName = UUID.randomUUID() + extension;

            Path filePath = directory.resolve(fileName).normalize();

            if (!filePath.startsWith(directory)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Đường dẫn không hợp lệ");
            }

            file.transferTo(filePath);

            String imageUrl = "/uploads/products/" + fileName;

            Integer currentCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM product_images WHERE product_id = ?",
                    Integer.class, id);

            int sortOrder = currentCount == null ? 0 : currentCount;

            if (sortOrder >= 5) {
                Files.deleteIfExists(filePath);
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Mỗi sản phẩm chỉ được có tối đa 5 ảnh");
            }

            jdbcTemplate.update(
                    "INSERT INTO product_images (product_id, image_url, sort_order) VALUES (?, ?, ?)",
                    id, imageUrl, sortOrder);

            // Ảnh đầu tiên là ảnh bìa
            if (sortOrder == 0) {
                jdbcTemplate.update(
                        "UPDATE products SET image_url = ? WHERE id = ?",
                        imageUrl, id);
            }

            return Map.of(
                    "success", true,
                    "message", "Tải ảnh thành công",
                    "imageUrl", imageUrl,
                    "sortOrder", sortOrder
            );

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể lưu ảnh");
        }
    }
}
