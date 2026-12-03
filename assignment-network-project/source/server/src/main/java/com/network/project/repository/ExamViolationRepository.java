package com.network.project.repository;

import com.network.project.entity.ExamAttempt;
import com.network.project.entity.ExamViolation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamViolationRepository extends JpaRepository<ExamViolation, Long> {
    List<ExamViolation> findByAttemptOrderByOccurredAtDesc(ExamAttempt attempt);
    long countByAttempt(ExamAttempt attempt);
}
