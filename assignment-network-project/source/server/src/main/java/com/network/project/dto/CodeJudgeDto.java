package com.network.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class CodeJudgeDto {

    public static class TestCaseRequest {
        private String inputData = "";
        private String expectedOutput = "";
        private BigDecimal score = BigDecimal.valueOf(1.00);
        private boolean hidden = false;

        public String getInputData() { return inputData; }
        public void setInputData(String inputData) { this.inputData = inputData; }
        public String getExpectedOutput() { return expectedOutput; }
        public void setExpectedOutput(String expectedOutput) { this.expectedOutput = expectedOutput; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public boolean isHidden() { return hidden; }
        public void setHidden(boolean hidden) { this.hidden = hidden; }
    }

    public static class CreateProblemRequest {
        @NotNull(message = "Id lớp học không được để trống")
        private Long classId;

        @NotBlank(message = "Tiêu đề bài thi code không được để trống")
        private String title;

        @NotBlank(message = "Đề bài không được để trống")
        private String description;

        private String allowedLanguages = "JAVA,PYTHON";
        private int timeLimitMs = 2000;
        private int memoryLimitMb = 128;
        private boolean enableProctoring = false;
        private int maxViolations = 3;
        private String starterCode;
        private Instant startTime;
        private Instant endTime;
        private List<TestCaseRequest> testCases;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getAllowedLanguages() { return allowedLanguages; }
        public void setAllowedLanguages(String allowedLanguages) { this.allowedLanguages = allowedLanguages; }
        public int getTimeLimitMs() { return timeLimitMs; }
        public void setTimeLimitMs(int timeLimitMs) { this.timeLimitMs = timeLimitMs; }
        public int getMemoryLimitMb() { return memoryLimitMb; }
        public void setMemoryLimitMb(int memoryLimitMb) { this.memoryLimitMb = memoryLimitMb; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public String getStarterCode() { return starterCode; }
        public void setStarterCode(String starterCode) { this.starterCode = starterCode; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public List<TestCaseRequest> getTestCases() { return testCases; }
        public void setTestCases(List<TestCaseRequest> testCases) { this.testCases = testCases; }
    }

    public static class TestCaseDto {
        private Long id;
        private int testOrder;
        private String inputData;
        private String expectedOutput;
        private BigDecimal score;
        private boolean hidden;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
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

    public static class ProblemResponse {
        private Long id;
        private Long classId;
        private String title;
        private String description;
        private String allowedLanguages;
        private int timeLimitMs;
        private int memoryLimitMb;
        private boolean enableProctoring;
        private int maxViolations;
        private int myViolationsCount;
        private String starterCode;
        private Instant startTime;
        private Instant endTime;
        private Instant createdAt;
        private int testCaseCount;
        private BigDecimal maxScore;
        private BigDecimal myBestScore;
        private int totalSubmissions;
        private List<TestCaseDto> testCases;

        public int getMyViolationsCount() { return myViolationsCount; }
        public void setMyViolationsCount(int myViolationsCount) { this.myViolationsCount = myViolationsCount; }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getAllowedLanguages() { return allowedLanguages; }
        public void setAllowedLanguages(String allowedLanguages) { this.allowedLanguages = allowedLanguages; }
        public int getTimeLimitMs() { return timeLimitMs; }
        public void setTimeLimitMs(int timeLimitMs) { this.timeLimitMs = timeLimitMs; }
        public int getMemoryLimitMb() { return memoryLimitMb; }
        public void setMemoryLimitMb(int memoryLimitMb) { this.memoryLimitMb = memoryLimitMb; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public String getStarterCode() { return starterCode; }
        public void setStarterCode(String starterCode) { this.starterCode = starterCode; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public int getTestCaseCount() { return testCaseCount; }
        public void setTestCaseCount(int testCaseCount) { this.testCaseCount = testCaseCount; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public BigDecimal getMyBestScore() { return myBestScore; }
        public void setMyBestScore(BigDecimal myBestScore) { this.myBestScore = myBestScore; }
        public int getTotalSubmissions() { return totalSubmissions; }
        public void setTotalSubmissions(int totalSubmissions) { this.totalSubmissions = totalSubmissions; }
        public List<TestCaseDto> getTestCases() { return testCases; }
        public void setTestCases(List<TestCaseDto> testCases) { this.testCases = testCases; }
    }

    public static class SubmitCodeRequest {
        @NotBlank(message = "Ngôn ngữ không được để trống")
        private String language;

        @NotBlank(message = "Mã nguồn không được để trống")
        private String sourceCode;

        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
        public String getSourceCode() { return sourceCode; }
        public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }
    }

    public static class SubmissionResponse {
        private Long id;
        private Long problemId;
        private Long studentId;
        private String studentName;
        private String studentEmail;
        private String language;
        private String sourceCode;
        private String status;
        private int passedTests;
        private int totalTests;
        private BigDecimal score;
        private BigDecimal maxScore;
        private long executionTimeMs;
        private String compileOutput;
        private Instant submittedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getProblemId() { return problemId; }
        public void setProblemId(Long problemId) { this.problemId = problemId; }
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentEmail() { return studentEmail; }
        public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
        public String getSourceCode() { return sourceCode; }
        public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public int getPassedTests() { return passedTests; }
        public void setPassedTests(int passedTests) { this.passedTests = passedTests; }
        public int getTotalTests() { return totalTests; }
        public void setTotalTests(int totalTests) { this.totalTests = totalTests; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public long getExecutionTimeMs() { return executionTimeMs; }
        public void setExecutionTimeMs(long executionTimeMs) { this.executionTimeMs = executionTimeMs; }
        public String getCompileOutput() { return compileOutput; }
        public void setCompileOutput(String compileOutput) { this.compileOutput = compileOutput; }
        public Instant getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    }

    public static class CodeViolationRequest {
        @NotBlank(message = "Loại vi phạm không được để trống")
        private String violationType;
        private String details;

        public String getViolationType() { return violationType; }
        public void setViolationType(String violationType) { this.violationType = violationType; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
    }

    public static class CodeViolationResponse {
        private int currentViolationsCount;
        private int maxViolations;
        private boolean locked;
        private String details;

        public CodeViolationResponse() {}
        public CodeViolationResponse(int currentViolationsCount, int maxViolations, boolean locked, String details) {
            this.currentViolationsCount = currentViolationsCount;
            this.maxViolations = maxViolations;
            this.locked = locked;
            this.details = details;
        }

        public int getCurrentViolationsCount() { return currentViolationsCount; }
        public void setCurrentViolationsCount(int currentViolationsCount) { this.currentViolationsCount = currentViolationsCount; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public boolean isLocked() { return locked; }
        public void setLocked(boolean locked) { this.locked = locked; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
    }

    public static class ProblemItemRequest {
        @NotBlank(message = "Tiêu đề bài code không được để trống")
        private String title;
        @NotBlank(message = "Đề bài không được để trống")
        private String description;
        private int timeLimitMs = 2000;
        private int memoryLimitMb = 128;
        private String starterCode;
        private List<TestCaseRequest> testCases;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getTimeLimitMs() { return timeLimitMs; }
        public void setTimeLimitMs(int timeLimitMs) { this.timeLimitMs = timeLimitMs; }
        public int getMemoryLimitMb() { return memoryLimitMb; }
        public void setMemoryLimitMb(int memoryLimitMb) { this.memoryLimitMb = memoryLimitMb; }
        public String getStarterCode() { return starterCode; }
        public void setStarterCode(String starterCode) { this.starterCode = starterCode; }
        public List<TestCaseRequest> getTestCases() { return testCases; }
        public void setTestCases(List<TestCaseRequest> testCases) { this.testCases = testCases; }
    }

    public static class CreateCodeExamRequest {
        @NotNull(message = "Id lớp học không được để trống")
        private Long classId;
        @NotBlank(message = "Tiêu đề bài thi code không được để trống")
        private String title;
        private String description;
        private String allowedLanguages = "JAVA,PYTHON";
        private boolean enableProctoring = false;
        private int maxViolations = 3;
        private Instant startTime;
        private Instant endTime;
        private List<ProblemItemRequest> problems;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getAllowedLanguages() { return allowedLanguages; }
        public void setAllowedLanguages(String allowedLanguages) { this.allowedLanguages = allowedLanguages; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public List<ProblemItemRequest> getProblems() { return problems; }
        public void setProblems(List<ProblemItemRequest> problems) { this.problems = problems; }
    }

    public static class CodeExamAttemptDto {
        private Long studentId;
        private String studentName;
        private String studentEmail;
        private String status;
        private BigDecimal totalScore;
        private BigDecimal maxScore;
        private int violationsCount;
        private Instant submittedAt;

        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentEmail() { return studentEmail; }
        public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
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

    public static class CodeExamResponse {
        private Long id;
        private Long classId;
        private String title;
        private String description;
        private String allowedLanguages;
        private boolean enableProctoring;
        private int maxViolations;
        private Instant startTime;
        private Instant endTime;
        private Instant createdAt;
        private int problemCount;
        private BigDecimal maxScore;
        private BigDecimal myTotalScore;
        private String myAttemptStatus;
        private int myViolationsCount;
        private int submittedStudentsCount;
        private List<ProblemResponse> problems;
        private List<CodeExamAttemptDto> studentAttempts;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getAllowedLanguages() { return allowedLanguages; }
        public void setAllowedLanguages(String allowedLanguages) { this.allowedLanguages = allowedLanguages; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public int getProblemCount() { return problemCount; }
        public void setProblemCount(int problemCount) { this.problemCount = problemCount; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public BigDecimal getMyTotalScore() { return myTotalScore; }
        public void setMyTotalScore(BigDecimal myTotalScore) { this.myTotalScore = myTotalScore; }
        public String getMyAttemptStatus() { return myAttemptStatus; }
        public void setMyAttemptStatus(String myAttemptStatus) { this.myAttemptStatus = myAttemptStatus; }
        public int getMyViolationsCount() { return myViolationsCount; }
        public void setMyViolationsCount(int myViolationsCount) { this.myViolationsCount = myViolationsCount; }
        public int getSubmittedStudentsCount() { return submittedStudentsCount; }
        public void setSubmittedStudentsCount(int submittedStudentsCount) { this.submittedStudentsCount = submittedStudentsCount; }
        public List<ProblemResponse> getProblems() { return problems; }
        public void setProblems(List<ProblemResponse> problems) { this.problems = problems; }
        public List<CodeExamAttemptDto> getStudentAttempts() { return studentAttempts; }
        public void setStudentAttempts(List<CodeExamAttemptDto> studentAttempts) { this.studentAttempts = studentAttempts; }
    }

    public static class ProblemStatItem {
        private Long problemId;
        private int questionOrder;
        private String title;
        private BigDecimal maxScore;
        private int attemptedStudents;
        private int acceptedStudents;
        private double correctPercentage;

        public Long getProblemId() { return problemId; }
        public void setProblemId(Long problemId) { this.problemId = problemId; }
        public int getQuestionOrder() { return questionOrder; }
        public void setQuestionOrder(int questionOrder) { this.questionOrder = questionOrder; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public int getAttemptedStudents() { return attemptedStudents; }
        public void setAttemptedStudents(int attemptedStudents) { this.attemptedStudents = attemptedStudents; }
        public int getAcceptedStudents() { return acceptedStudents; }
        public void setAcceptedStudents(int acceptedStudents) { this.acceptedStudents = acceptedStudents; }
        public double getCorrectPercentage() { return correctPercentage; }
        public void setCorrectPercentage(double correctPercentage) { this.correctPercentage = correctPercentage; }
    }

    public static class CodeStudentStatDetail {
        private Long studentId;
        private String studentName;
        private String studentEmail;
        private BigDecimal totalScore;
        private BigDecimal maxScore;
        private int solvedProblemsCount;
        private int totalProblemsCount;
        private int violationsCount;
        private String status;
        private Instant submittedAt;
        private List<BigDecimal> problemScores;

        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentEmail() { return studentEmail; }
        public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
        public BigDecimal getTotalScore() { return totalScore; }
        public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public int getSolvedProblemsCount() { return solvedProblemsCount; }
        public void setSolvedProblemsCount(int solvedProblemsCount) { this.solvedProblemsCount = solvedProblemsCount; }
        public int getTotalProblemsCount() { return totalProblemsCount; }
        public void setTotalProblemsCount(int totalProblemsCount) { this.totalProblemsCount = totalProblemsCount; }
        public int getViolationsCount() { return violationsCount; }
        public void setViolationsCount(int violationsCount) { this.violationsCount = violationsCount; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Instant getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
        public List<BigDecimal> getProblemScores() { return problemScores; }
        public void setProblemScores(List<BigDecimal> problemScores) { this.problemScores = problemScores; }
    }

    public static class CodeExamStatisticsResponse {
        private Long examId;
        private Long classId;
        private String title;
        private BigDecimal maxScore;
        private int totalAttempts;
        private int submittedCount;
        private double averageScore;
        private double highestScore;
        private double lowestScore;
        private double passRate;
        private Map<String, Integer> scoreDistribution;
        private List<ProblemStatItem> problemStats;
        private List<CodeStudentStatDetail> studentAttempts;

        public Long getExamId() { return examId; }
        public void setExamId(Long examId) { this.examId = examId; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public BigDecimal getMaxScore() { return maxScore; }
        public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }
        public int getTotalAttempts() { return totalAttempts; }
        public void setTotalAttempts(int totalAttempts) { this.totalAttempts = totalAttempts; }
        public int getSubmittedCount() { return submittedCount; }
        public void setSubmittedCount(int submittedCount) { this.submittedCount = submittedCount; }
        public double getAverageScore() { return averageScore; }
        public void setAverageScore(double averageScore) { this.averageScore = averageScore; }
        public double getHighestScore() { return highestScore; }
        public void setHighestScore(double highestScore) { this.highestScore = highestScore; }
        public double getLowestScore() { return lowestScore; }
        public void setLowestScore(double lowestScore) { this.lowestScore = lowestScore; }
        public double getPassRate() { return passRate; }
        public void setPassRate(double passRate) { this.passRate = passRate; }
        public Map<String, Integer> getScoreDistribution() { return scoreDistribution; }
        public void setScoreDistribution(Map<String, Integer> scoreDistribution) { this.scoreDistribution = scoreDistribution; }
        public List<ProblemStatItem> getProblemStats() { return problemStats; }
        public void setProblemStats(List<ProblemStatItem> problemStats) { this.problemStats = problemStats; }
        public List<CodeStudentStatDetail> getStudentAttempts() { return studentAttempts; }
        public void setStudentAttempts(List<CodeStudentStatDetail> studentAttempts) { this.studentAttempts = studentAttempts; }
    }
}
