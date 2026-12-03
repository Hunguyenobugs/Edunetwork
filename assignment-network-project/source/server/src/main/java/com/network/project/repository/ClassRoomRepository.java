package com.network.project.repository;

import com.network.project.entity.ClassRoom;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassRoomRepository extends JpaRepository<ClassRoom, Long> {
    Optional<ClassRoom> findByCode(String code);
    List<ClassRoom> findByTeacherOrderByCreatedAtDesc(User teacher);
    boolean existsByCode(String code);
}
