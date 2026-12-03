package com.network.project;

import com.network.project.entity.*;
import com.network.project.repository.ExamAnswerRepository;
import com.network.project.repository.ExamAttemptRepository;
import com.network.project.repository.ExamQuestionRepository;
import com.network.project.service.ExamGradingService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class ExamGradingServiceTest {

    @Test
    @DisplayName("Kiem thu tinh diem va cham thi trac nghiem tu dong")
    public void testGradingAccuracy() {
        ExamAttemptRepository attemptRepo = Mockito.mock(ExamAttemptRepository.class);
        ExamQuestionRepository questionRepo = Mockito.mock(ExamQuestionRepository.class);
        ExamAnswerRepository answerRepo = Mockito.mock(ExamAnswerRepository.class);

        ExamGradingService gradingService = new ExamGradingService(attemptRepo, questionRepo, answerRepo);

        Exam exam = new Exam();
        exam.setId(100L);
        exam.setTitle("De kiem tra mang");

        ExamQuestion q1 = new ExamQuestion();
        q1.setId(1L);
        q1.setExam(exam);
        q1.setScore(BigDecimal.valueOf(1.00));

        ExamQuestion q2 = new ExamQuestion();
        q2.setId(2L);
        q2.setExam(exam);
        q2.setScore(BigDecimal.valueOf(1.00));

        ExamOption opt1Correct = new ExamOption(q1, "A", "TCP", true);
        ExamOption opt2Wrong = new ExamOption(q2, "A", "80", false);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(500L);
        attempt.setExam(exam);

        ExamAnswer ans1 = new ExamAnswer(attempt, q1, opt1Correct);
        ExamAnswer ans2 = new ExamAnswer(attempt, q2, opt2Wrong);

        when(questionRepo.findByExamOrderByQuestionOrderAsc(exam)).thenReturn(List.of(q1, q2));
        when(answerRepo.findByAttempt(attempt)).thenReturn(List.of(ans1, ans2));
        when(attemptRepo.save(any(ExamAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExamAttempt result = gradingService.gradeAttempt(attempt, "SUBMITTED");

        Assertions.assertNotNull(result);
        Assertions.assertEquals("SUBMITTED", result.getStatus());
        Assertions.assertEquals(1, result.getCorrectAnswersCount());
        Assertions.assertEquals(1, result.getWrongAnswersCount());
        Assertions.assertEquals(0, result.getUnansweredCount());
        // 1 dung tren 2 cau -> 5.00 diem
        Assertions.assertEquals(0, BigDecimal.valueOf(5.00).compareTo(result.getTotalScore()));
    }
}
