package com.network.project.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public class NotificationDto {

    public static class NotificationResponse {
        private Long id;
        private String title;
        private String content;
        private String link;
        private boolean isRead;
        private Instant createdAt;

        public NotificationResponse() {}
        public NotificationResponse(Long id, String title, String content, String link, boolean isRead, Instant createdAt) {
            this.id = id;
            this.title = title;
            this.content = content;
            this.link = link;
            this.isRead = isRead;
            this.createdAt = createdAt;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getLink() { return link; }
        public void setLink(String link) { this.link = link; }
        @JsonProperty("isRead")
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }
}
