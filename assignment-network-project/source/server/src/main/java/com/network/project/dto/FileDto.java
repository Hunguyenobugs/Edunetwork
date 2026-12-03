package com.network.project.dto;

import java.time.Instant;

public class FileDto {

    public static class FileResponse {
        private Long id;
        private String fileUuid;
        private String originalName;
        private String mimeType;
        private Long fileSize;
        private Instant createdAt;

        public FileResponse() {}
        public FileResponse(Long id, String fileUuid, String originalName, String mimeType, Long fileSize, Instant createdAt) {
            this.id = id;
            this.fileUuid = fileUuid;
            this.originalName = originalName;
            this.mimeType = mimeType;
            this.fileSize = fileSize;
            this.createdAt = createdAt;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getFileUuid() { return fileUuid; }
        public void setFileUuid(String fileUuid) { this.fileUuid = fileUuid; }
        public String getOriginalName() { return originalName; }
        public void setOriginalName(String originalName) { this.originalName = originalName; }
        public String getMimeType() { return mimeType; }
        public void setMimeType(String mimeType) { this.mimeType = mimeType; }
        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }
}
