package com.network.project.repository;

import com.network.project.entity.ClassMember;
import com.network.project.entity.ClassRoom;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassMemberRepository extends JpaRepository<ClassMember, Long> {
    List<ClassMember> findByStudentOrderByJoinedAtDesc(User student);
    List<ClassMember> findByClassRoomOrderByJoinedAtAsc(ClassRoom classRoom);
    List<ClassMember> findByClassRoom(ClassRoom classRoom);
    long countByClassRoom(ClassRoom classRoom);

    @Query("SELECT cm.classRoom FROM ClassMember cm WHERE cm.student = :student")
    List<ClassRoom> findClassRoomsByStudent(@Param("student") User student);

    Optional<ClassMember> findByClassRoomAndStudent(ClassRoom classRoom, User student);
    boolean existsByClassRoomAndStudent(ClassRoom classRoom, User student);
    void deleteByClassRoomAndStudent(ClassRoom classRoom, User student);
}