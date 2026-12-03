package com.network.project.repository;

import com.network.project.entity.ExamAnswer;
import com.network.project.entity.ExamAttempt;
import com.network.project.entity.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAnswerRepository extends JpaRepository<ExamAnswer, Long> {
    List<ExamAnswer> findByAttempt(ExamAttempt attempt);
    Optional<ExamAnswer> findByAttemptAndQuestion(ExamAttempt attempt, ExamQuestion question);
}
