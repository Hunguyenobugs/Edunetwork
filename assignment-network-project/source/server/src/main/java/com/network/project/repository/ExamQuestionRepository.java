package com.network.project.repository;

import com.network.project.entity.Exam;
import com.network.project.entity.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, Long> {
    List<ExamQuestion> findByExamOrderByQuestionOrderAsc(Exam exam);
}
