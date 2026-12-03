package com.network.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class AssignmentDto {

    public static class CreateAssignmentRequest {
        @NotNull(message = "Id lop hoc khong duoc de trong")
        private Long classId;

        @NotBlank(message = "Tieu de bai tap khong duoc de trong")
        private String title;

        private String description;
        private Long attachmentFileId;
        private Instant startTime;
        private Instant endTime;
        private boolean allowLateSubmission = true;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getAttachmentFileId() { return attachmentFileId; }
        public void setAttachmentFileId(Long attachmentFileId) { this.attachmentFileId = attachmentFileId; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public boolean isAllowLateSubmission() { return allowLateSubmission; }
        public void setAllowLateSubmission(boolean allowLateSubmission) { this.allowLateSubmission = allowLateSubmission; }
    }

    public static class GradeSubmissionRequest {
        @NotNull(message = "Diem khong duoc de trong")
        private BigDecimal score;
        private String feedback;

        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
    }

    public static class GradeHistoryDto {
        private Long id;
        private String gradedByName;
        private BigDecimal oldScore;
        private BigDecimal newScore;
        private String feedback;
        private Instant changedAt;

        public GradeHistoryDto() {}
        public GradeHistoryDto(Long id, String gradedByName, BigDecimal oldScore, BigDecimal newScore, String feedback, Instant changedAt) {
            this.id = id;
            this.gradedByName = gradedByName;
            this.oldScore = oldScore;
            this.newScore = newScore;
            this.feedback = feedback;
            this.changedAt = changedAt;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getGradedByName() { return gradedByName; }
        public void setGradedByName(String gradedByName) { this.gradedByName = gradedByName; }
        public BigDecimal getOldScore() { return oldScore; }
        public void setOldScore(BigDecimal oldScore) { this.oldScore = oldScore; }
        public BigDecimal getNewScore() { return newScore; }
        public void setNewScore(BigDecimal newScore) { this.newScore = newScore; }
        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
        public Instant getChangedAt() { return changedAt; }
        public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
    }

    public static class SubmissionDto {
        private Long id;
        private Long studentId;
        private String studentName;
        private String studentEmail;
        private Long fileId;
        private String fileUuid;
        private String fileName;
        private Instant submittedAt;
        private boolean isLate;
        private BigDecimal score;
        private String feedback;
        private Instant gradedAt;
        private String gradedByName;
        private List<GradeHistoryDto> gradeHistories;

        public SubmissionDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentEmail() { return studentEmail; }
        public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
        public Long getFileId() { return fileId; }
        public void setFileId(Long fileId) { this.fileId = fileId; }
        public String getFileUuid() { return fileUuid; }
        public void setFileUuid(String fileUuid) { this.fileUuid = fileUuid; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public Instant getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
        public boolean isLate() { return isLate; }
        public void setLate(boolean late) { isLate = late; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
        public Instant getGradedAt() { return gradedAt; }
        public void setGradedAt(Instant gradedAt) { this.gradedAt = gradedAt; }
        public String getGradedByName() { return gradedByName; }
        public void setGradedByName(String gradedByName) { this.gradedByName = gradedByName; }
        public List<GradeHistoryDto> getGradeHistories() { return gradeHistories; }
        public void setGradeHistories(List<GradeHistoryDto> gradeHistories) { this.gradeHistories = gradeHistories; }
    }

    public static class AssignmentResponse {
        private Long id;
        private Long classId;
        private String title;
        private String description;
        private Long attachmentFileId;
        private String attachmentFileUuid;
        private String attachmentFileName;
        private Instant startTime;
        private Instant endTime;
        private boolean allowLateSubmission;
        private Instant createdAt;
        private int totalSubmissions;
        private int unGradedSubmissions;
        private boolean submittedByMe;
        private BigDecimal myScore;
        private SubmissionDto mySubmission;

        public AssignmentResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getAttachmentFileId() { return attachmentFileId; }
        public void setAttachmentFileId(Long attachmentFileId) { this.attachmentFileId = attachmentFileId; }
        public String getAttachmentFileUuid() { return attachmentFileUuid; }
        public void setAttachmentFileUuid(String attachmentFileUuid) { this.attachmentFileUuid = attachmentFileUuid; }
        public String getAttachmentFileName() { return attachmentFileName; }
        public void setAttachmentFileName(String attachmentFileName) { this.attachmentFileName = attachmentFileName; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public boolean isAllowLateSubmission() { return allowLateSubmission; }
        public void setAllowLateSubmission(boolean allowLateSubmission) { this.allowLateSubmission = allowLateSubmission; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public int getTotalSubmissions() { return totalSubmissions; }
        public void setTotalSubmissions(int totalSubmissions) { this.totalSubmissions = totalSubmissions; }
        public int getUnGradedSubmissions() { return unGradedSubmissions; }
        public void setUnGradedSubmissions(int unGradedSubmissions) { this.unGradedSubmissions = unGradedSubmissions; }
        public boolean isSubmittedByMe() { return submittedByMe; }
        public void setSubmittedByMe(boolean submittedByMe) { this.submittedByMe = submittedByMe; }
        public BigDecimal getMyScore() { return myScore; }
        public void setMyScore(BigDecimal myScore) { this.myScore = myScore; }
        public SubmissionDto getMySubmission() { return mySubmission; }
        public void setMySubmission(SubmissionDto mySubmission) { this.mySubmission = mySubmission; }
    }
}
