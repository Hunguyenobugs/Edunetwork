package com.network.project.repository;

import com.network.project.entity.QuestionBankOption;
import com.network.project.entity.QuestionBankQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionBankOptionRepository extends JpaRepository<QuestionBankOption, Long> {
    List<QuestionBankOption> findByQuestionOrderByOptionLabelAsc(QuestionBankQuestion question);
}
