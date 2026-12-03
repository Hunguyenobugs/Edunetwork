package com.network.project.repository;

import com.network.project.entity.CodeProblem;
import com.network.project.entity.CodeViolation;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CodeViolationRepository extends JpaRepository<CodeViolation, Long> {
    long countByProblemAndStudent(CodeProblem problem, User student);
    List<CodeViolation> findByProblemOrderByCreatedAtDesc(CodeProblem problem);
}
