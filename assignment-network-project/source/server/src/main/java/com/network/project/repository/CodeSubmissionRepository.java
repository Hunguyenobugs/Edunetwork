package com.network.project.repository;

import com.network.project.entity.CodeProblem;
import com.network.project.entity.CodeSubmission;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CodeSubmissionRepository extends JpaRepository<CodeSubmission, Long> {
    List<CodeSubmission> findByProblemOrderBySubmittedAtDesc(CodeProblem problem);
    List<CodeSubmission> findByProblemAndStudentOrderBySubmittedAtDesc(CodeProblem problem, User student);
}
