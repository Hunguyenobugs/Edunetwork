package com.network.project.service;

import com.network.project.entity.Exam;
import com.network.project.entity.ExamAttempt;
import com.network.project.repository.ExamAttemptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class ExamAutoSubmitScheduler {

    private static final Logger log = LoggerFactory.getLogger(ExamAutoSubmitScheduler.class);

    private final ExamAttemptRepository examAttemptRepository;
    private final ExamGradingService examGradingService;

    public ExamAutoSubmitScheduler(
            ExamAttemptRepository examAttemptRepository,
            ExamGradingService examGradingService
    ) {
        this.examAttemptRepository = examAttemptRepository;
        this.examGradingService = examGradingService;
    }

    // Quet cac phien lam bai qua han ngay khi he thong khoi dong (phuc hoi sau khi server restart/ngu)
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("Khoi dong he thong: Quet cac phien thi con dang do (IN_PROGRESS)...");
        scanAndAutoSubmitExpiredAttempts();
    }

    // Dinh ky quet moi 15 giay de tu dong nop bai khi thi sinh het gio
    @Scheduled(fixedDelay = 15000)
    public void scheduledAutoSubmit() {
        scanAndAutoSubmitExpiredAttempts();
    }

    @Transactional
    public void scanAndAutoSubmitExpiredAttempts() {
        List<ExamAttempt> inProgressAttempts = examAttemptRepository.findByStatus("IN_PROGRESS");
        Instant now = Instant.now();

        for (ExamAttempt attempt : inProgressAttempts) {
            try {
                Exam exam = attempt.getExam();
                // Han nop bai: Gio bat dau + Thoi luong lam bai (phut) + 15 giay do tre mang (buffer)
                Instant deadline = attempt.getStartedAt()
                        .plus(exam.getDurationMinutes(), ChronoUnit.MINUTES)
                        .plusSeconds(15);

                Instant examEndTime = exam.getEndTime();

                if (now.isAfter(deadline) || (examEndTime != null && now.isAfter(examEndTime))) {
                    log.info("Tu dong cham va nop bai het gio cho thi sinh: {} (AttemptId: {})",
                            attempt.getStudent().getEmail(), attempt.getId());
                    examGradingService.gradeAttempt(attempt, "AUTO_SUBMITTED_TIMEOUT");
                }
            } catch (Exception e) {
                log.error("Loi khi tu dong nop bai cho attempt {}: {}", attempt.getId(), e.getMessage());
            }
        }
    }
}
