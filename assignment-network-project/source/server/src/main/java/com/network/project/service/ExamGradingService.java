package com.network.project.service;

import com.network.project.entity.*;
import com.network.project.repository.ExamAnswerRepository;
import com.network.project.repository.ExamAttemptRepository;
import com.network.project.repository.ExamQuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ExamGradingService {

    private final ExamAttemptRepository examAttemptRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamAnswerRepository examAnswerRepository;

    public ExamGradingService(
            ExamAttemptRepository examAttemptRepository,
            ExamQuestionRepository examQuestionRepository,
            ExamAnswerRepository examAnswerRepository
    ) {
        this.examAttemptRepository = examAttemptRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examAnswerRepository = examAnswerRepository;
    }

    @Transactional
    public ExamAttempt gradeAttempt(ExamAttempt attempt, String targetStatus) {
        Exam exam = attempt.getExam();
        List<ExamQuestion> questions = examQuestionRepository.findByExamOrderByQuestionOrderAsc(exam);
        List<ExamAnswer> answers = examAnswerRepository.findByAttempt(attempt);

        Map<Long, ExamOption> answerMap = answers.stream()
                .filter(a -> a.getSelectedOption() != null)
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), ExamAnswer::getSelectedOption, (k1, k2) -> k1));

        int correctCount = 0;
        int wrongCount = 0;
        int unansweredCount = 0;
        BigDecimal earnedRawScore = BigDecimal.ZERO;
        BigDecimal totalRawPossibleScore = BigDecimal.ZERO;

        for (ExamQuestion q : questions) {
            BigDecimal questionScore = q.getScore() != null ? q.getScore() : BigDecimal.valueOf(1.00);
            totalRawPossibleScore = totalRawPossibleScore.add(questionScore);

            ExamOption selected = answerMap.get(q.getId());
            if (selected == null) {
                unansweredCount++;
            } else if (selected.isCorrect()) {
                correctCount++;
                earnedRawScore = earnedRawScore.add(questionScore);
            } else {
                wrongCount++;
            }
        }

        // Quy doi ve thang diem 10.00
        BigDecimal finalScore;
        if (totalRawPossibleScore.compareTo(BigDecimal.ZERO) > 0) {
            finalScore = earnedRawScore.multiply(BigDecimal.valueOf(10.00))
                    .divide(totalRawPossibleScore, 2, RoundingMode.HALF_UP);
        } else {
            finalScore = BigDecimal.ZERO;
        }

        attempt.setTotalScore(finalScore);
        attempt.setCorrectAnswersCount(correctCount);
        attempt.setWrongAnswersCount(wrongCount);
        attempt.setUnansweredCount(unansweredCount);
        attempt.setStatus(targetStatus != null ? targetStatus : "SUBMITTED");
        attempt.setSubmittedAt(Instant.now());

        return examAttemptRepository.save(attempt);
    }
}
