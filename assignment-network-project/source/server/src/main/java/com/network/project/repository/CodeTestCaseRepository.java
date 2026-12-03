package com.network.project.repository;

import com.network.project.entity.CodeProblem;
import com.network.project.entity.CodeTestCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CodeTestCaseRepository extends JpaRepository<CodeTestCase, Long> {
    List<CodeTestCase> findByProblemOrderByTestOrderAsc(CodeProblem problem);
}
