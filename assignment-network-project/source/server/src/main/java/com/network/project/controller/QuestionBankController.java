package com.network.project.controller;

import com.network.project.dto.ExamDto;
import com.network.project.dto.QuestionBankDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.QuestionBankService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/classes/{classId}/question-bank")
public class QuestionBankController {

    private final QuestionBankService questionBankService;
    private final UserRepository userRepository;

    public QuestionBankController(QuestionBankService questionBankService, UserRepository userRepository) {
        this.questionBankService = questionBankService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<QuestionBankDto.BankQuestionResponse>> listQuestions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @RequestParam(defaultValue = "EXAM") String type
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.listQuestions(user, classId, type));
    }

    @PostMapping
    public ResponseEntity<QuestionBankDto.BankQuestionResponse> addQuestion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @RequestParam(defaultValue = "EXAM") String type,
            @Valid @RequestBody ExamDto.QuestionRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.addQuestion(user, classId, type, request));
    }

    @PostMapping("/batch")
    public ResponseEntity<List<QuestionBankDto.BankQuestionResponse>> addQuestionsBatch(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @RequestParam(defaultValue = "EXAM") String type,
            @RequestBody QuestionBankDto.BatchCreateRequest request
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.addQuestionsBatch(user, classId, type, request.getQuestions()));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<QuestionBankDto.BankQuestionResponse>> importFromFile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @RequestParam(defaultValue = "EXAM") String type,
            @RequestParam("file") MultipartFile file
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.importFromFile(user, classId, type, file));
    }

    @DeleteMapping("/{questionId}")
    public ResponseEntity<Map<String, String>> deleteQuestion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @PathVariable Long questionId
    ) {
        User user = getUser(principal);
        questionBankService.deleteQuestion(user, classId, questionId);
        return ResponseEntity.ok(Map.of("message", "Đã xóa câu hỏi khỏi ngân hàng"));
    }

    @GetMapping("/random")
    public ResponseEntity<List<ExamDto.QuestionRequest>> getRandomQuestions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @RequestParam(defaultValue = "EXAM") String type,
            @RequestParam int count
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.getRandomQuestions(user, classId, type, count));
    }

    @GetMapping("/practice/info")
    public ResponseEntity<Map<String, Object>> getPracticeBankInfo(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.getPracticeBankInfo(user, classId));
    }

    @GetMapping("/practice/generate")
    public ResponseEntity<List<QuestionBankDto.BankQuestionResponse>> generatePracticeQuiz(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long classId,
            @RequestParam(defaultValue = "10") int count
    ) {
        User user = getUser(principal);
        return ResponseEntity.ok(questionBankService.generatePracticeQuiz(user, classId, count));
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng"));
    }
}
