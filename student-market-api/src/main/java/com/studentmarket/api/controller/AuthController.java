
package com.studentmarket.api.controller;

import com.studentmarket.api.service.EmailService;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final FirebaseAuth firebaseAuth;

    private final SecureRandom random = new SecureRandom();

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public AuthController(
            JdbcTemplate jdbcTemplate,
            EmailService emailService,
            FirebaseApp firebaseApp) {

        this.jdbcTemplate = jdbcTemplate;
        this.emailService = emailService;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.firebaseAuth = FirebaseAuth.getInstance(firebaseApp);
    }

    // ================= ĐĂNG KÝ =================

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @RequestBody RegisterRequest request) {

        Map<String, Object> result = new HashMap<>();

        if (request.fullName == null || request.fullName.trim().isEmpty()
                || request.email == null || request.email.trim().isEmpty()
                || request.password == null || request.password.length() < 8) {

            result.put("success", false);
            result.put("message",
                    "Vui lòng nhập đầy đủ thông tin. Mật khẩu tối thiểu 8 ký tự.");

            return ResponseEntity.badRequest().body(result);
        }

        String email = request.email.trim().toLowerCase();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Integer.class,
                email
        );

        if (count != null && count > 0) {
            result.put("success", false);
            result.put("message", "Email đã được đăng ký.");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(result);
        }

        String passwordHash = passwordEncoder.encode(request.password);

        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, phone, password_hash) " +
                        "VALUES (?, ?, ?, ?)",
                request.fullName.trim(),
                email,
                request.phone,
                passwordHash
        );

        result.put("success", true);
        result.put("message", "Đăng ký tài khoản thành công.");

        return ResponseEntity.ok(result);
    }

    // ================= ĐĂNG NHẬP =================

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody LoginRequest request) {

        Map<String, Object> result = new HashMap<>();

        if (request.email == null || request.password == null
                || request.email.trim().isEmpty()
                || request.password.isEmpty()) {

            result.put("success", false);
            result.put("message",
                    "Vui lòng nhập email hoặc số điện thoại và mật khẩu.");

            return ResponseEntity.badRequest().body(result);
        }

        String account = request.email.trim();

        List<Map<String, Object>> users = jdbcTemplate.queryForList(
                "SELECT id, full_name, email, phone, password_hash, " +
                        "firebase_uid, role, account_status " +
                        "FROM users WHERE LOWER(email) = LOWER(?) OR phone = ?",
                account,
                account
        );

        if (users.isEmpty()) {
            result.put("success", false);
            result.put("message", "Tài khoản chưa được đăng ký.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        Map<String, Object> user = users.get(0);

        String passwordHash = (String) user.get("password_hash");

        if (passwordHash == null ||
                !passwordEncoder.matches(request.password, passwordHash)) {

            result.put("success", false);
            result.put("message", "Mật khẩu không chính xác.");

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // Kiểm tra trạng thái tài khoản
        String accountStatus = user.get("account_status") == null
                ? "ACTIVE"
                : user.get("account_status").toString();

        if ("LOCKED".equalsIgnoreCase(accountStatus)) {
            result.put("success", false);
            result.put("message",
                    "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên.");

            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        if ("PENDING".equalsIgnoreCase(accountStatus)) {
            result.put("success", false);
            result.put("message",
                    "Tài khoản đang chờ duyệt. Vui lòng thử lại sau.");

            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        if (!"ACTIVE".equalsIgnoreCase(accountStatus)) {
            result.put("success", false);
            result.put("message", "Trạng thái tài khoản không hợp lệ.");

            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        try {
            // Tạo UID cố định theo tài khoản Student Market
            String firebaseUid = "sm_user_" + user.get("id");

            // Lưu UID vào SQLite
            String oldFirebaseUid = (String) user.get("firebase_uid");

            if (!firebaseUid.equals(oldFirebaseUid)) {
                jdbcTemplate.update(
                        "UPDATE users SET firebase_uid = ? WHERE id = ?",
                        firebaseUid,
                        user.get("id")
                );
            }

            // Tạo Firebase Custom Token
            String firebaseToken =
                    firebaseAuth.createCustomToken(firebaseUid);

            result.put("success", true);
            result.put("message", "Đăng nhập thành công.");
            result.put("userId", user.get("id"));
            result.put("fullName", user.get("full_name"));
            result.put("email", user.get("email"));
            result.put("role", user.get("role"));
            result.put("firebaseToken", firebaseToken);

            return ResponseEntity.ok(result);

        } catch (FirebaseAuthException e) {
            e.printStackTrace();

            result.put("success", false);
            result.put("message",
                    "Không thể xác thực Firebase. Vui lòng thử lại.");

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(result);
        }
    }

    // ================= GỬI OTP =================

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @RequestBody ForgotPasswordRequest request) {

        Map<String, Object> result = new HashMap<>();

        if (request.email == null || request.email.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "Vui lòng nhập email.");
            return ResponseEntity.badRequest().body(result);
        }

        String email = request.email.trim().toLowerCase();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE LOWER(email) = ?",
                Integer.class,
                email
        );

        if (count == null || count == 0) {
            result.put("success", false);
            result.put("message", "Email chưa được đăng ký.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // Giới hạn gửi lại OTP trong 60 giây
        List<Map<String, Object>> recentOtp = jdbcTemplate.queryForList(
                "SELECT created_at FROM password_reset_otps " +
                        "WHERE email = ? ORDER BY id DESC LIMIT 1",
                email
        );

        if (!recentOtp.isEmpty()) {
            String createdAt = (String) recentOtp.get(0).get("created_at");

            LocalDateTime lastCreated =
                    LocalDateTime.parse(createdAt, formatter);

            if (lastCreated.plusSeconds(60).isAfter(LocalDateTime.now())) {
                result.put("success", false);
                result.put("message",
                        "Vui lòng đợi 60 giây trước khi gửi lại OTP.");

                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                        .body(result);
            }
        }

        // Tạo OTP 6 chữ số
        String otp = String.format("%06d", random.nextInt(1000000));

        String otpHash = passwordEncoder.encode(otp);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiry = now.plusMinutes(5);

        // Đánh dấu OTP cũ đã sử dụng
        jdbcTemplate.update(
                "UPDATE password_reset_otps SET is_used = 1 " +
                        "WHERE email = ? AND is_used = 0",
                email
        );

        // Lưu OTP mới
        jdbcTemplate.update(
                "INSERT INTO password_reset_otps " +
                        "(email, otp_hash, expires_at, is_used, attempts, created_at) " +
                        "VALUES (?, ?, ?, 0, 0, ?)",
                email,
                otpHash,
                expiry.format(formatter),
                now.format(formatter)
        );

        try {
            emailService.sendOtpEmail(email, otp);

        } catch (Exception e) {
            jdbcTemplate.update(
                    "UPDATE password_reset_otps SET is_used = 1 " +
                            "WHERE email = ? AND is_used = 0",
                    email
            );

            result.put("success", false);
            result.put("message",
                    "Không thể gửi email OTP. Vui lòng thử lại.");

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(result);
        }

        result.put("success", true);
        result.put("message", "Mã OTP đã được gửi đến email của bạn.");

        return ResponseEntity.ok(result);
    }

    // ================= ĐẶT LẠI MẬT KHẨU =================

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @RequestBody ResetPasswordRequest request) {

        Map<String, Object> result = new HashMap<>();

        if (request.email == null || request.otp == null
                || request.newPassword == null
                || request.newPassword.length() < 8) {

            result.put("success", false);
            result.put("message",
                    "Thông tin không hợp lệ. Mật khẩu tối thiểu 8 ký tự.");

            return ResponseEntity.badRequest().body(result);
        }

        String email = request.email.trim().toLowerCase();

        if (!request.otp.matches("\\d{6}")) {
            result.put("success", false);
            result.put("message", "OTP phải gồm 6 chữ số.");
            return ResponseEntity.badRequest().body(result);
        }

        List<Map<String, Object>> records = jdbcTemplate.queryForList(
                "SELECT * FROM password_reset_otps " +
                        "WHERE email = ? AND is_used = 0 " +
                        "ORDER BY id DESC LIMIT 1",
                email
        );

        if (records.isEmpty()) {
            result.put("success", false);
            result.put("message",
                    "OTP không tồn tại hoặc đã được sử dụng.");

            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> record = records.get(0);

        String otpHash = (String) record.get("otp_hash");
        String expiresAt = (String) record.get("expires_at");

        Number attemptsNumber = (Number) record.get("attempts");
        int attempts = attemptsNumber == null
                ? 0 : attemptsNumber.intValue();

        if (attempts >= 5) {
            jdbcTemplate.update(
                    "UPDATE password_reset_otps SET is_used = 1 WHERE id = ?",
                    record.get("id")
            );

            result.put("success", false);
            result.put("message", "Bạn đã nhập sai OTP quá 5 lần.");

            return ResponseEntity.badRequest().body(result);
        }

        LocalDateTime expiry =
                LocalDateTime.parse(expiresAt, formatter);

        if (LocalDateTime.now().isAfter(expiry)) {
            jdbcTemplate.update(
                    "UPDATE password_reset_otps SET is_used = 1 WHERE id = ?",
                    record.get("id")
            );

            result.put("success", false);
            result.put("message",
                    "OTP đã hết hạn. Vui lòng yêu cầu mã mới.");

            return ResponseEntity.badRequest().body(result);
        }

        if (!passwordEncoder.matches(request.otp, otpHash)) {
            jdbcTemplate.update(
                    "UPDATE password_reset_otps SET attempts = attempts + 1 " +
                            "WHERE id = ?",
                    record.get("id")
            );

            result.put("success", false);
            result.put("message", "OTP không chính xác.");

            return ResponseEntity.badRequest().body(result);
        }

        // Cập nhật mật khẩu mới
        String newPasswordHash =
                passwordEncoder.encode(request.newPassword);

        int updated = jdbcTemplate.update(
                "UPDATE users SET password_hash = ? WHERE LOWER(email) = ?",
                newPasswordHash,
                email
        );

        if (updated == 0) {
            result.put("success", false);
            result.put("message", "Không tìm thấy tài khoản.");

            return ResponseEntity.badRequest().body(result);
        }

        // Đánh dấu OTP đã sử dụng
        jdbcTemplate.update(
                "UPDATE password_reset_otps SET is_used = 1 WHERE id = ?",
                record.get("id")
        );

        result.put("success", true);
        result.put("message", "Đặt lại mật khẩu thành công.");

        return ResponseEntity.ok(result);
    }

    // ================= ĐỔI MẬT KHẨU =================

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(
            @RequestBody ChangePasswordRequest request) {

        Map<String, Object> result = new HashMap<>();

        if (request.userId <= 0
                || request.currentPassword == null
                || request.newPassword == null
                || request.newPassword.length() < 8) {

            result.put("success", false);
            result.put("message",
                    "Thông tin không hợp lệ. Mật khẩu mới tối thiểu 8 ký tự.");

            return ResponseEntity.badRequest().body(result);
        }

        List<Map<String, Object>> users = jdbcTemplate.queryForList(
                "SELECT password_hash FROM users WHERE id = ?",
                request.userId
        );

        if (users.isEmpty()) {
            result.put("success", false);
            result.put("message", "Không tìm thấy tài khoản.");

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        String passwordHash =
                (String) users.get(0).get("password_hash");

        if (passwordHash == null
                || !passwordEncoder.matches(
                request.currentPassword, passwordHash)) {

            result.put("success", false);
            result.put("message", "Mật khẩu hiện tại không chính xác.");

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        if (request.currentPassword.equals(request.newPassword)) {
            result.put("success", false);
            result.put("message",
                    "Mật khẩu mới phải khác mật khẩu hiện tại.");

            return ResponseEntity.badRequest().body(result);
        }

        String newPasswordHash =
                passwordEncoder.encode(request.newPassword);

        jdbcTemplate.update(
                "UPDATE users SET password_hash = ? WHERE id = ?",
                newPasswordHash,
                request.userId
        );

        result.put("success", true);
        result.put("message", "Đổi mật khẩu thành công.");

        return ResponseEntity.ok(result);
    }

    public static class ChangePasswordRequest {
        public int userId;
        public String currentPassword;
        public String newPassword;
    }

    // ================= REQUEST MODELS =================

    public static class LoginRequest {
        public String email;
        public String password;
    }

    public static class RegisterRequest {
        public String fullName;
        public String email;
        public String phone;
        public String password;
    }

    public static class ForgotPasswordRequest {
        public String email;
    }

    public static class ResetPasswordRequest {
        public String email;
        public String otp;
        public String newPassword;
    }

}
