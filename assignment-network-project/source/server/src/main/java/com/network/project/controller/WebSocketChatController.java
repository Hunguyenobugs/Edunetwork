package com.network.project.controller;

import com.network.project.dto.ExamDto;
import com.network.project.dto.MessageDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.ChatService;
import com.network.project.service.ExamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class WebSocketChatController {

    private static final Logger log = LoggerFactory.getLogger(WebSocketChatController.class);

    private final ChatService chatService;
    private final ExamService examService;
    private final UserRepository userRepository;

    public WebSocketChatController(
            ChatService chatService,
            ExamService examService,
            UserRepository userRepository
    ) {
        this.chatService = chatService;
        this.examService = examService;
        this.userRepository = userRepository;
    }

    @MessageMapping("/chat.send")
    public void handleChatMessage(Principal principal, @Payload MessageDto.SendMessageRequest request) {
        if (principal == null) {
            log.warn("Principal is null on WebSocket message");
            return;
        }
        User user = userRepository.findByEmail(principal.getName()).orElse(null);
        if (user != null) {
            chatService.sendMessage(user, request);
        }
    }

    @MessageMapping("/exam.{examId}.violation")
    public void handleExamViolation(
            Principal principal,
            @DestinationVariable Long examId,
            @Payload ExamDto.ViolationReportRequest request
    ) {
        if (principal == null) {
            return;
        }
        User user = userRepository.findByEmail(principal.getName()).orElse(null);
        if (user != null) {
            examService.recordViolation(user, examId, request);
        }
    }
}
