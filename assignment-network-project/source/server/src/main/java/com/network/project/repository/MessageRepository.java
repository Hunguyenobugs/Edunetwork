package com.network.project.repository;

import com.network.project.entity.Conversation;
import com.network.project.entity.Message;
import com.network.project.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    Slice<Message> findByConversationOrderByCreatedAtDesc(Conversation conversation, Pageable pageable);

    @Query("SELECT COUNT(m) FROM Message m WHERE m.conversation = :conversation AND m.sender <> :user AND m.isRead = false")
    long countUnreadMessages(@Param("conversation") Conversation conversation, @Param("user") User user);

    @Query("SELECT COUNT(m) FROM Message m WHERE (m.conversation.userOne = :user OR m.conversation.userTwo = :user) AND m.sender <> :user AND m.isRead = false")
    long countTotalUnreadMessagesForUser(@Param("user") User user);

    @Modifying
    @Query("UPDATE Message m SET m.isRead = true WHERE m.conversation = :conversation AND m.sender <> :user AND m.isRead = false")
    void markAllAsRead(@Param("conversation") Conversation conversation, @Param("user") User user);
}
