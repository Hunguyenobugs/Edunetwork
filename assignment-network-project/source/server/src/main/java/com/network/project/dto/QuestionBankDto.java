package com.network.project.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class QuestionBankDto {

    public static class BatchCreateRequest {
        private List<ExamDto.QuestionRequest> questions;

        public List<ExamDto.QuestionRequest> getQuestions() { return questions; }
        public void setQuestions(List<ExamDto.QuestionRequest> questions) { this.questions = questions; }
    }

    public static class BankQuestionResponse {
        private Long id;
        private Long classId;
        private String content;
        private BigDecimal score;
        private String explanation;
        private String bankType;
        private Instant createdAt;
        private List<ExamDto.OptionDto> options;

        public BankQuestionResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public String getBankType() { return bankType; }
        public void setBankType(String bankType) { this.bankType = bankType; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public List<ExamDto.OptionDto> getOptions() { return options; }
        public void setOptions(List<ExamDto.OptionDto> options) { this.options = options; }
    }
}
