package com.network.project.repository;

import com.network.project.entity.ClassRoom;
import com.network.project.entity.CodeExam;
import com.network.project.entity.CodeProblem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CodeProblemRepository extends JpaRepository<CodeProblem, Long> {
    List<CodeProblem> findByClassRoomOrderByCreatedAtDesc(ClassRoom classRoom);
    List<CodeProblem> findByCodeExamOrderByProblemOrderAsc(CodeExam codeExam);
    List<CodeProblem> findByClassRoomAndCodeExamIsNullOrderByCreatedAtDesc(ClassRoom classRoom);
}
