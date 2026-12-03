package com.network.project.repository;

import com.network.project.entity.AssignmentSubmission;
import com.network.project.entity.GradeHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GradeHistoryRepository extends JpaRepository<GradeHistory, Long> {
    List<GradeHistory> findBySubmissionOrderByChangedAtDesc(AssignmentSubmission submission);
}
