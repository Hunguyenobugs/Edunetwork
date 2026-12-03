package com.network.project.repository;

import com.network.project.entity.Assignment;
import com.network.project.entity.ClassRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByClassRoomOrderByCreatedAtDesc(ClassRoom classRoom);
}
