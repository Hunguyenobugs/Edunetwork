package com.network.project.controller;

import com.network.project.dto.AssignmentDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.AssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final UserRepository userRepository;

    public AssignmentController(AssignmentService assignmentService, UserRepository userRepository) {
        this.assignmentService = assignmentService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<AssignmentDto.AssignmentResponse> createAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AssignmentDto.CreateAssignmentRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(assignmentService.createAssignment(user, request));
    }

    @GetMapping("/classes/{classId}")
    public ResponseEntity<List<AssignmentDto.AssignmentResponse>> getAssignmentsByClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(assignmentService.getAssignmentsByClass(user, classId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AssignmentDto.AssignmentResponse> getAssignmentDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(assignmentService.getAssignmentDetail(user, id));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<AssignmentDto.SubmissionDto> submitAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody Map<String, Long> payload
    ) {
        User user = getUser(principal);
        Long fileId = payload.get("fileId");
        return ResponseEntity.ok(assignmentService.submitAssignment(user, id, fileId));
    }

    @GetMapping("/{id}/submissions")
    public ResponseEntity<List<AssignmentDto.SubmissionDto>> getSubmissions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(assignmentService.getSubmissions(user, id));
    }

    @PostMapping("/submissions/{id}/grade")
    public ResponseEntity<AssignmentDto.SubmissionDto> gradeSubmission(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AssignmentDto.GradeSubmissionRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(assignmentService.gradeSubmission(user, id, request));
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi dung"));
    }
}
