package com.network.project.repository;

import com.network.project.entity.ClassRoom;
import com.network.project.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByClassRoomOrderByCreatedAtDesc(ClassRoom classRoom);
    List<Exam> findByClassRoomAndStatusOrderByCreatedAtDesc(ClassRoom classRoom, String status);
}
