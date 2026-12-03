package com.network.project.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "code_test_cases")
public class CodeTestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_id", nullable = false)
    private CodeProblem problem;

    @Column(name = "test_order", nullable = false)
    private int testOrder = 1;

    @Column(name = "input_data", columnDefinition = "TEXT", nullable = false)
    private String inputData = "";

    @Column(name = "expected_output", columnDefinition = "TEXT", nullable = false)
    private String expectedOutput = "";

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal score = BigDecimal.valueOf(1.00);

    @Column(name = "is_hidden", nullable = false)
    private boolean hidden = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CodeProblem getProblem() { return problem; }
    public void setProblem(CodeProblem problem) { this.problem = problem; }
    public int getTestOrder() { return testOrder; }
    public void setTestOrder(int testOrder) { this.testOrder = testOrder; }
    public String getInputData() { return inputData; }
    public void setInputData(String inputData) { this.inputData = inputData; }
    public String getExpectedOutput() { return expectedOutput; }
    public void setExpectedOutput(String expectedOutput) { this.expectedOutput = expectedOutput; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
}
