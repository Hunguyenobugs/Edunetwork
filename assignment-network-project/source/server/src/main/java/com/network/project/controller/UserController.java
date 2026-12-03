package com.network.project.controller;

import com.network.project.dto.AuthDto;
import com.network.project.dto.NotificationDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.AuthService;
import com.network.project.service.NotificationService;
import com.network.project.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public UserController(
            UserService userService,
            AuthService authService,
            NotificationService notificationService,
            UserRepository userRepository
    ) {
        this.userService = userService;
        this.authService = authService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<AuthDto.UserResponse> getCurrentUser(@AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal);
        return ResponseEntity.ok(userService.getProfile(user));
    }

    @PutMapping("/me")
    public ResponseEntity<AuthDto.UserResponse> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body
    ) {
        User user = getUser(principal);
        String fullName = body.getOrDefault("fullName", user.getFullName());
        return ResponseEntity.ok(userService.updateProfile(user, fullName));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AuthDto.ChangePasswordRequest request
    ) {
        User user = getUser(principal);
        authService.changePassword(user, request);
        return ResponseEntity.ok(Map.of("message", "Doi mat khau thanh cong"));
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationDto.NotificationResponse>> getNotifications(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(notificationService.getMyNotifications(user, page, size));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Map<String, String>> markNotificationsRead(@AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal);
        notificationService.markAllAsRead(user);
        return ResponseEntity.ok(Map.of("message", "Da danh dau doc tat ca thong bao"));
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, String>> markNotificationRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        notificationService.markAsReadById(user, id);
        return ResponseEntity.ok(Map.of("message", "Da danh dau da doc thong bao"));
    }

    @GetMapping("/notifications/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadNotificationCount(@AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal);
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(user)));
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi dung"));
    }
}
