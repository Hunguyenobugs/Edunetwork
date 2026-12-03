package com.network.project.repository;

import com.network.project.entity.ClassRoom;
import com.network.project.entity.Conversation;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @Query("SELECT c FROM Conversation c WHERE c.classRoom = :classRoom AND " +
           "((c.userOne = :u1 AND c.userTwo = :u2) OR (c.userOne = :u2 AND c.userTwo = :u1))")
    Optional<Conversation> findByClassRoomAndUsers(@Param("classRoom") ClassRoom classRoom,
                                                  @Param("u1") User u1,
                                                  @Param("u2") User u2);

    @Query("SELECT c FROM Conversation c WHERE c.classRoom = :classRoom AND (c.userOne = :user OR c.userTwo = :user) ORDER BY c.updatedAt DESC")
    List<Conversation> findByClassRoomAndUser(@Param("classRoom") ClassRoom classRoom, @Param("user") User user);
}
