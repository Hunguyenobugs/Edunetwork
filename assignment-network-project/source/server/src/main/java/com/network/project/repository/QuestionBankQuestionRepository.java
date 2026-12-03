package com.network.project.repository;

import com.network.project.entity.ClassRoom;
import com.network.project.entity.QuestionBankQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionBankQuestionRepository extends JpaRepository<QuestionBankQuestion, Long> {
    List<QuestionBankQuestion> findByClassRoomOrderByCreatedAtDesc(ClassRoom classRoom);
    List<QuestionBankQuestion> findByClassRoomAndBankTypeOrderByCreatedAtDesc(ClassRoom classRoom, String bankType);
    long countByClassRoom(ClassRoom classRoom);
    long countByClassRoomAndBankType(ClassRoom classRoom, String bankType);
}
