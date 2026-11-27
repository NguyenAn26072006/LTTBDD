
package com.studentmarket.api.controller;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;

import com.studentmarket.api.service.ChatService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final FirebaseAuth firebaseAuth;

    public ChatController(
            ChatService chatService,
            FirebaseApp firebaseApp) {

        this.chatService = chatService;
        this.firebaseAuth = FirebaseAuth.getInstance(firebaseApp);
    }

    // TẠO HOẶC LẤY CUỘC TRÒ CHUYỆN
    @PostMapping("/conversations/{productId}")
    public Map<String, Object> createConversation(
            @RequestHeader("Authorization") String authorization,
            @PathVariable int productId) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Thiếu Firebase ID Token"
            );
        }

        String token = authorization.substring(7).trim();

        if (token.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Firebase ID Token không hợp lệ"
            );
        }

        try {
            // XÁC THỰC TOKEN FIREBASE
            FirebaseToken decoded =
                    firebaseAuth.verifyIdToken(token);

            // LẤY UID ĐÃ ĐƯỢC FIREBASE XÁC THỰC
            String buyerUid = decoded.getUid();

            // TẠO HOẶC LẤY CUỘC TRÒ CHUYỆN
            return chatService.createOrGetConversation(
                    buyerUid,
                    productId
            );

        } catch (FirebaseAuthException
                 | IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Phiên đăng nhập Firebase không hợp lệ"
            );
        }
    }
}
