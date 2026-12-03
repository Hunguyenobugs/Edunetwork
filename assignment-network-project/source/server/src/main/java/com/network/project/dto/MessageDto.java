package com.network.project.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public class MessageDto {

    public static class SendMessageRequest {
        @NotNull(message = "Id cuoc hoi thoai khong duoc de trong")
        private Long conversationId;

        private String content;
        private Long attachmentFileId;

        public Long getConversationId() { return conversationId; }
        public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Long getAttachmentFileId() { return attachmentFileId; }
        public void setAttachmentFileId(Long attachmentFileId) { this.attachmentFileId = attachmentFileId; }
    }

    public static class OpenConversationRequest {
        @NotNull(message = "Id lop hoc khong duoc de trong")
        private Long classId;

        @NotNull(message = "Id nguoi nhan khong duoc de trong")
        private Long peerUserId;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public Long getPeerUserId() { return peerUserId; }
        public void setPeerUserId(Long peerUserId) { this.peerUserId = peerUserId; }
    }

    public static class AttachmentDto {
        private Long fileId;
        private String fileUuid;
        private String originalName;
        private String mimeType;
        private Long fileSize;

        public AttachmentDto() {}
        public AttachmentDto(Long fileId, String fileUuid, String originalName, String mimeType, Long fileSize) {
            this.fileId = fileId;
            this.fileUuid = fileUuid;
            this.originalName = originalName;
            this.mimeType = mimeType;
            this.fileSize = fileSize;
        }

        public Long getFileId() { return fileId; }
        public void setFileId(Long fileId) { this.fileId = fileId; }
        public String getFileUuid() { return fileUuid; }
        public void setFileUuid(String fileUuid) { this.fileUuid = fileUuid; }
        public String getOriginalName() { return originalName; }
        public void setOriginalName(String originalName) { this.originalName = originalName; }
        public String getMimeType() { return mimeType; }
        public void setMimeType(String mimeType) { this.mimeType = mimeType; }
        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    }

    public static class ChatMessageResponse {
        private Long id;
        private Long conversationId;
        private Long senderId;
        private String senderName;
        private String content;
        private boolean isRead;
        private Instant createdAt;
        private List<AttachmentDto> attachments;

        public ChatMessageResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getConversationId() { return conversationId; }
        public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public List<AttachmentDto> getAttachments() { return attachments; }
        public void setAttachments(List<AttachmentDto> attachments) { this.attachments = attachments; }
    }

    public static class ConversationResponse {
        private Long id;
        private Long classId;
        private Long peerId;
        private String peerName;
        private String peerEmail;
        private String peerRole;
        private String lastMessage;
        private Instant lastMessageTime;
        private long unreadCount;
        private boolean isOnline;

        public ConversationResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public Long getPeerId() { return peerId; }
        public void setPeerId(Long peerId) { this.peerId = peerId; }
        public String getPeerName() { return peerName; }
        public void setPeerName(String peerName) { this.peerName = peerName; }
        public String getPeerEmail() { return peerEmail; }
        public void setPeerEmail(String peerEmail) { this.peerEmail = peerEmail; }
        public String getPeerRole() { return peerRole; }
        public void setPeerRole(String peerRole) { this.peerRole = peerRole; }
        public String getLastMessage() { return lastMessage; }
        public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
        public Instant getLastMessageTime() { return lastMessageTime; }
        public void setLastMessageTime(Instant lastMessageTime) { this.lastMessageTime = lastMessageTime; }
        public long getUnreadCount() { return unreadCount; }
        public void setUnreadCount(long unreadCount) { this.unreadCount = unreadCount; }
        public boolean isOnline() { return isOnline; }
        public void setOnline(boolean online) { isOnline = online; }
    }
}
