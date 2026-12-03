package com.network.project.repository;

import com.network.project.entity.ExamOption;
import com.network.project.entity.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamOptionRepository extends JpaRepository<ExamOption, Long> {
    List<ExamOption> findByQuestionOrderByOptionLabelAsc(ExamQuestion question);
}
