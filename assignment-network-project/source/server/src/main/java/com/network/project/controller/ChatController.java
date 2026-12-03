package com.network.project.controller;

import com.network.project.dto.MessageDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;

    public ChatController(ChatService chatService, UserRepository userRepository) {
        this.chatService = chatService;
        this.userRepository = userRepository;
    }

    @PostMapping("/conversations")
    public ResponseEntity<MessageDto.ConversationResponse> getOrCreateConversation(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody MessageDto.OpenConversationRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(chatService.getOrCreateConversation(user, request));
    }

    @GetMapping("/classes/{classId}/conversations")
    public ResponseEntity<List<MessageDto.ConversationResponse>> getMyConversations(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(chatService.getMyConversationsInClass(user, classId));
    }

    @GetMapping("/conversations/{id}/messages")
    public ResponseEntity<List<MessageDto.ChatMessageResponse>> getMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(chatService.getMessages(user, id, page, size));
    }

    @PostMapping("/messages")
    public ResponseEntity<MessageDto.ChatMessageResponse> sendMessage(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody MessageDto.SendMessageRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(chatService.sendMessage(user, request));
    }

    @PostMapping("/conversations/{id}/read")
    public ResponseEntity<Map<String, String>> markRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        chatService.markConversationAsRead(user, id);
        return ResponseEntity.ok(Map.of("message", "Da danh dau da doc"));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal);
        return ResponseEntity.ok(Map.of("unreadCount", chatService.getTotalUnreadCount(user)));
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi dung"));
    }
}
