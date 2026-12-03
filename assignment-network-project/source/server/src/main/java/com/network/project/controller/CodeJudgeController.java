package com.network.project.controller;

import com.network.project.dto.CodeJudgeDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.CodeJudgeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/code-judge")
public class CodeJudgeController {

    private final CodeJudgeService codeJudgeService;
    private final UserRepository userRepository;

    public CodeJudgeController(CodeJudgeService codeJudgeService, UserRepository userRepository) {
        this.codeJudgeService = codeJudgeService;
        this.userRepository = userRepository;
    }

    @PostMapping("/exams")
    public ResponseEntity<CodeJudgeDto.CodeExamResponse> createCodeExam(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CodeJudgeDto.CreateCodeExamRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.createCodeExam(user, request));
    }

    @GetMapping("/classes/{classId}/exams")
    public ResponseEntity<List<CodeJudgeDto.CodeExamResponse>> listCodeExamsByClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.listCodeExamsByClass(user, classId));
    }

    @GetMapping("/exams/{examId}")
    public ResponseEntity<CodeJudgeDto.CodeExamResponse> getCodeExamDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long examId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.getCodeExamDetail(user, examId));
    }

    @PostMapping("/exams/{examId}/finish")
    public ResponseEntity<CodeJudgeDto.CodeExamAttemptDto> finishCodeExam(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long examId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.finishCodeExam(user, examId));
    }

    @PostMapping("/exams/{examId}/violation")
    public ResponseEntity<CodeJudgeDto.CodeViolationResponse> recordExamViolation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long examId,
            @Valid @RequestBody CodeJudgeDto.CodeViolationRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.recordExamViolation(user, examId, request));
    }

    @GetMapping("/exams/{examId}/statistics")
    public ResponseEntity<CodeJudgeDto.CodeExamStatisticsResponse> getCodeExamStatistics(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long examId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.getCodeExamStatistics(user, examId));
    }

    @GetMapping("/exams/{examId}/export-csv")
    public ResponseEntity<byte[]> exportCodeExamCsv(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long examId
    ) {
        User user = getUser(principal);
        String csvContent = codeJudgeService.exportCodeExamResultsCsv(user, examId);
        byte[] csvBytes = csvContent.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"code_exam_results_" + examId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }

    @PostMapping("/problems")
    public ResponseEntity<CodeJudgeDto.ProblemResponse> createProblem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CodeJudgeDto.CreateProblemRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.createProblem(user, request));
    }

    @GetMapping("/classes/{classId}/problems")
    public ResponseEntity<List<CodeJudgeDto.ProblemResponse>> listProblemsByClass(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.listProblemsByClass(user, classId));
    }

    @GetMapping("/problems/{problemId}")
    public ResponseEntity<CodeJudgeDto.ProblemResponse> getProblemDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long problemId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.getProblemDetail(user, problemId));
    }

    @GetMapping("/problems/{problemId}/submissions")
    public ResponseEntity<List<CodeJudgeDto.SubmissionResponse>> listSubmissions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long problemId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.listSubmissions(user, problemId));
    }

    @PostMapping("/problems/{problemId}/violation")
    public ResponseEntity<CodeJudgeDto.CodeViolationResponse> recordViolation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long problemId,
            @Valid @RequestBody CodeJudgeDto.CodeViolationRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(codeJudgeService.recordViolation(user, problemId, request));
    }

    @PostMapping(value = "/problems/{problemId}/submit-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter submitCodeStream(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long problemId,
            @Valid @RequestBody CodeJudgeDto.SubmitCodeRequest request
    ) {
        User user = getUser(principal);
        return codeJudgeService.submitAndStream(user, problemId, request);
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng"));
    }
}
