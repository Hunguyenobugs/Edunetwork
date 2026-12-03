package com.network.project.controller;

import com.network.project.dto.ExamDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.ExamParserService;
import com.network.project.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;
    private final ExamParserService examParserService;
    private final UserRepository userRepository;

    public ExamController(ExamService examService, ExamParserService examParserService, UserRepository userRepository) {
        this.examService = examService;
        this.examParserService = examParserService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<ExamDto.ExamResponse> createExam(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ExamDto.CreateExamRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.createExam(user, request));
    }

    @PostMapping(value = "/preview-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ExamDto.QuestionRequest>> previewExamFile(
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(examParserService.parseFile(file));
    }

    @GetMapping("/classes/{classId}")
    public ResponseEntity<List<ExamDto.ExamResponse>> getExamsByClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.getExamsByClass(user, classId));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ExamDto.ExamStartResponse> startExam(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.startOrResumeExam(user, id));
    }

    @PostMapping("/{id}/draft")
    public ResponseEntity<Void> saveDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody ExamDto.SaveDraftRequest request
    ) {
        User user = getUser(principal);
        examService.saveDraftAnswer(user, id, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/violation")
    public ResponseEntity<ExamDto.ViolationEventResponse> recordViolation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ExamDto.ViolationReportRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.recordViolation(user, id, request));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ExamDto.ExamResponse> submitExam(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.submitExam(user, id));
    }

    @GetMapping("/{id}/teacher-detail")
    public ResponseEntity<ExamDto.TeacherExamDetailResponse> getTeacherExamDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.getTeacherExamDetail(user, id));
    }

    @GetMapping("/{id}/my-review")
    public ResponseEntity<ExamDto.ExamReviewResponse> getMyReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.getMyExamReview(user, id));
    }

    @GetMapping("/{id}/statistics")
    public ResponseEntity<ExamDto.ExamStatisticsResponse> getStatistics(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(examService.getExamStatistics(user, id));
    }

    @GetMapping("/{id}/export-csv")
    public ResponseEntity<byte[]> exportCsv(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        User user = getUser(principal);
        String csvContent = examService.exportExamResultsCsv(user, id);
        byte[] csvBytes = csvContent.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"exam_results_" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi dung"));
    }
}
