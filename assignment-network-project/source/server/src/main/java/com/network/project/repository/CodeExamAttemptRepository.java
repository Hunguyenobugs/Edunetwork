package com.network.project.repository;

import com.network.project.entity.CodeExam;
import com.network.project.entity.CodeExamAttempt;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CodeExamAttemptRepository extends JpaRepository<CodeExamAttempt, Long> {
    Optional<CodeExamAttempt> findByCodeExamAndStudent(CodeExam codeExam, User student);
    List<CodeExamAttempt> findByCodeExamOrderByTotalScoreDesc(CodeExam codeExam);
}
