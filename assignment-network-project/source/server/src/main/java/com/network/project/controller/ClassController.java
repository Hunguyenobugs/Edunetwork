package com.network.project.controller;

import com.network.project.dto.ClassDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.ClassService;
import com.network.project.service.QrCodeService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/classes")
public class ClassController {

    private final ClassService classService;
    private final QrCodeService qrCodeService;
    private final UserRepository userRepository;

    public ClassController(ClassService classService, QrCodeService qrCodeService, UserRepository userRepository) {
        this.classService = classService;
        this.qrCodeService = qrCodeService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<ClassDto.ClassResponse>> getMyClasses(@AuthenticationPrincipal UserPrincipal principal) {
        User user = getUser(principal);
        return ResponseEntity.ok(classService.getMyClasses(user));
    }

    @PostMapping
    public ResponseEntity<ClassDto.ClassResponse> createClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ClassDto.CreateClassRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(classService.createClass(user, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassDto.ClassDetailResponse> getClassDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(classService.getClassDetail(user, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClassDto.ClassResponse> updateClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ClassDto.UpdateClassRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(classService.updateClass(user, id, request));
    }

    @PostMapping(value = "/decode-qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> decodeQrImage(@RequestParam("file") MultipartFile file) {
        String text = qrCodeService.decodeQrCode(file);
        return ResponseEntity.ok(Map.of("text", text));
    }

    @PostMapping("/join")
    public ResponseEntity<ClassDto.ClassResponse> joinClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ClassDto.JoinClassRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(classService.joinClass(user, request.getCode()));
    }

    @PostMapping("/{id}/toggle-enrollment")
    public ResponseEntity<Map<String, String>> toggleEnrollment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        classService.toggleEnrollment(user, id);
        return ResponseEntity.ok(Map.of("message", "Thay doi trang thai nhan hoc sinh thanh cong"));
    }

    @DeleteMapping("/{id}/students/{studentId}")
    public ResponseEntity<Map<String, String>> removeStudent(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long studentId
    ) {
        User user = getUser(principal);
        classService.removeStudent(user, id, studentId);
        return ResponseEntity.ok(Map.of("message", "Da xoa hoc sinh khoi lop"));
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi dung"));
    }
}
