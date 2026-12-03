package com.network.project.repository;

import com.network.project.entity.Exam;
import com.network.project.entity.ExamAttempt;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    Optional<ExamAttempt> findByExamAndStudent(Exam exam, User student);
    boolean existsByExamAndStudent(Exam exam, User student);
    List<ExamAttempt> findByExamOrderByTotalScoreDesc(Exam exam);
    List<ExamAttempt> findByStatus(String status);
}
