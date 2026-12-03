package com.network.project.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "code_violations")
public class CodeViolation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_id", nullable = false)
    private CodeProblem problem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "violation_type", nullable = false, length = 50)
    private String violationType;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public CodeViolation() {}

    public CodeViolation(CodeProblem problem, User student, String violationType, String details) {
        this.problem = problem;
        this.student = student;
        this.violationType = violationType;
        this.details = details;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CodeProblem getProblem() { return problem; }
    public void setProblem(CodeProblem problem) { this.problem = problem; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public String getViolationType() { return violationType; }
    public void setViolationType(String violationType) { this.violationType = violationType; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
