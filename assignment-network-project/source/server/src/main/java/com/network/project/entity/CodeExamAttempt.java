package com.network.project.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "code_exam_attempts", uniqueConstraints = {
        @UniqueConstraint(name = "uq_code_exam_attempt", columnNames = {"code_exam_id", "student_id"})
})
public class CodeExamAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "code_exam_id", nullable = false)
    private CodeExam codeExam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(nullable = false, length = 30)
    private String status = "IN_PROGRESS";

    @Column(name = "total_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal totalScore = BigDecimal.ZERO;

    @Column(name = "max_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxScore = BigDecimal.ZERO;

    @Column(name = "violations_count", nullable = false)
    private int violationsCount = 0;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CodeExam getCodeExam() { return codeExam; }
    public void setCodeExam(CodeExam codeExam) { this.codeExam = codeExam; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getTotalScore() { return totalScore; }
    public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
    public BigDecimal getMaxScore() { return maxScore; }
    public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
    public int getViolationsCount() { return violationsCount; }
    public void setViolationsCount(int violationsCount) { this.violationsCount = violationsCount; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
}
