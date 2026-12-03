package com.network.project.repository;

import com.network.project.entity.Assignment;
import com.network.project.entity.AssignmentSubmission;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {
    List<AssignmentSubmission> findByAssignmentOrderBySubmittedAtAsc(Assignment assignment);
    Optional<AssignmentSubmission> findByAssignmentAndStudent(Assignment assignment, User student);
    boolean existsByAssignmentAndStudent(Assignment assignment, User student);
}
