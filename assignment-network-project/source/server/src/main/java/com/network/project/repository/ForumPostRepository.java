package com.network.project.repository;

import com.network.project.entity.ClassRoom;
import com.network.project.entity.ForumPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ForumPostRepository extends JpaRepository<ForumPost, Long> {

    List<ForumPost> findAllByOrderByPinnedDescCreatedAtDesc();

    List<ForumPost> findByClassRoomOrderByPinnedDescCreatedAtDesc(ClassRoom classRoom);

    List<ForumPost> findByClassRoomIsNullOrderByPinnedDescCreatedAtDesc();

    @Query("SELECT p FROM ForumPost p WHERE p.classRoom IN :classes OR p.classRoom IS NULL ORDER BY p.pinned DESC, p.createdAt DESC")
    List<ForumPost> findByClassRoomInOrClassRoomIsNull(@Param("classes") Collection<ClassRoom> classes);
}
