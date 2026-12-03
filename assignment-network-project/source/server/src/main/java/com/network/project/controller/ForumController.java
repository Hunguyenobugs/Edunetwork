package com.network.project.controller;

import com.network.project.dto.ForumDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.ForumService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/forum")
public class ForumController {

    private final ForumService forumService;
    private final UserRepository userRepository;

    public ForumController(ForumService forumService, UserRepository userRepository) {
        this.forumService = forumService;
        this.userRepository = userRepository;
    }

    @PostMapping("/posts")
    public ResponseEntity<ForumDto.PostResponse> createPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ForumDto.CreatePostRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(forumService.createPost(user, request));
    }

    @GetMapping("/posts")
    public ResponseEntity<List<ForumDto.PostResponse>> getPosts(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(forumService.getPosts(user, classId));
    }

    @GetMapping("/posts/{id}")
    public ResponseEntity<ForumDto.PostResponse> getPostDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(forumService.getPostDetail(user, id));
    }

    @PostMapping("/posts/{id}/comments")
    public ResponseEntity<ForumDto.CommentResponse> addComment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ForumDto.CreateCommentRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(forumService.addComment(user, id, request));
    }

    @PostMapping("/posts/{id}/toggle-pin")
    public ResponseEntity<ForumDto.PostResponse> togglePinPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(forumService.togglePinPost(user, id));
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Map<String, String>> deletePost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        forumService.deletePost(user, id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa bài viết thành công"));
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng"));
    }
}
