package com.network.project.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;

public class ForumDto {

    public static class CreatePostRequest {
        private Long classId;

        @NotBlank(message = "Tiêu đề bài viết không được để trống")
        private String title;

        @NotBlank(message = "Nội dung bài viết không được để trống")
        private String content;

        private Long attachmentFileId;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Long getAttachmentFileId() { return attachmentFileId; }
        public void setAttachmentFileId(Long attachmentFileId) { this.attachmentFileId = attachmentFileId; }
    }

    public static class CreateCommentRequest {
        @NotBlank(message = "Nội dung bình luận không được để trống")
        private String content;

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public static class CommentResponse {
        private Long id;
        private Long authorId;
        private String authorName;
        private String authorRole;
        private String content;
        private Instant createdAt;

        public CommentResponse() {}
        public CommentResponse(Long id, Long authorId, String authorName, String authorRole, String content, Instant createdAt) {
            this.id = id;
            this.authorId = authorId;
            this.authorName = authorName;
            this.authorRole = authorRole;
            this.content = content;
            this.createdAt = createdAt;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getAuthorId() { return authorId; }
        public void setAuthorId(Long authorId) { this.authorId = authorId; }
        public String getAuthorName() { return authorName; }
        public void setAuthorName(String authorName) { this.authorName = authorName; }
        public String getAuthorRole() { return authorRole; }
        public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class PostResponse {
        private Long id;
        private Long classId;
        private String className;
        private Long authorId;
        private String authorName;
        private String authorRole;
        private String title;
        private String content;
        private boolean pinned;
        private int commentCount;
        private Instant createdAt;
        private Instant updatedAt;
        private Long attachmentFileId;
        private String attachmentFileUuid;
        private String attachmentFileName;
        private String attachmentMimeType;
        private Long attachmentFileSize;
        private List<CommentResponse> comments;

        public PostResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public Long getAuthorId() { return authorId; }
        public void setAuthorId(Long authorId) { this.authorId = authorId; }
        public String getAuthorName() { return authorName; }
        public void setAuthorName(String authorName) { this.authorName = authorName; }
        public String getAuthorRole() { return authorRole; }
        public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isPinned() { return pinned; }
        public void setPinned(boolean pinned) { this.pinned = pinned; }
        public int getCommentCount() { return commentCount; }
        public void setCommentCount(int commentCount) { this.commentCount = commentCount; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
        public Long getAttachmentFileId() { return attachmentFileId; }
        public void setAttachmentFileId(Long attachmentFileId) { this.attachmentFileId = attachmentFileId; }
        public String getAttachmentFileUuid() { return attachmentFileUuid; }
        public void setAttachmentFileUuid(String attachmentFileUuid) { this.attachmentFileUuid = attachmentFileUuid; }
        public String getAttachmentFileName() { return attachmentFileName; }
        public void setAttachmentFileName(String attachmentFileName) { this.attachmentFileName = attachmentFileName; }
        public String getAttachmentMimeType() { return attachmentMimeType; }
        public void setAttachmentMimeType(String attachmentMimeType) { this.attachmentMimeType = attachmentMimeType; }
        public Long getAttachmentFileSize() { return attachmentFileSize; }
        public void setAttachmentFileSize(Long attachmentFileSize) { this.attachmentFileSize = attachmentFileSize; }
        public List<CommentResponse> getComments() { return comments; }
        public void setComments(List<CommentResponse> comments) { this.comments = comments; }
    }
}
