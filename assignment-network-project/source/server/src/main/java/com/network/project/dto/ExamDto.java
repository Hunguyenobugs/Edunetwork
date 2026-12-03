package com.network.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class ExamDto {

    public static class OptionRequest {
        @NotBlank(message = "Nhan dap an khong duoc de trong")
        private String optionLabel;

        @NotBlank(message = "Noi dung dap an khong duoc de trong")
        private String content;

        private boolean correct = false;

        public String getOptionLabel() { return optionLabel; }
        public void setOptionLabel(String optionLabel) { this.optionLabel = optionLabel; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isCorrect() { return correct; }
        public void setCorrect(boolean correct) { this.correct = correct; }
    }

    public static class QuestionRequest {
        private int questionOrder;

        @NotBlank(message = "Noi dung cau hoi khong duoc de trong")
        private String content;

        private BigDecimal score = BigDecimal.valueOf(1.00);
        private String explanation;
        private List<OptionRequest> options;

        public int getQuestionOrder() { return questionOrder; }
        public void setQuestionOrder(int questionOrder) { this.questionOrder = questionOrder; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public List<OptionRequest> getOptions() { return options; }
        public void setOptions(List<OptionRequest> options) { this.options = options; }
    }

    public static class CreateExamRequest {
        @NotNull(message = "Id lop hoc khong duoc de trong")
        private Long classId;

        @NotBlank(message = "Tieu de de thi khong duoc de trong")
        private String title;

        private String description;

        private int durationMinutes = 45;
        private Instant startTime;
        private Instant endTime;
        private boolean shuffleQuestions = true;
        private boolean shuffleOptions = true;
        private int maxViolations = 3;
        private boolean enableProctoring = true;
        private boolean showScoreImmediately = true;
        private String status = "DRAFT"; // DRAFT, PUBLISHED
        private List<QuestionRequest> questions;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public boolean isShuffleQuestions() { return shuffleQuestions; }
        public void setShuffleQuestions(boolean shuffleQuestions) { this.shuffleQuestions = shuffleQuestions; }
        public boolean isShuffleOptions() { return shuffleOptions; }
        public void setShuffleOptions(boolean shuffleOptions) { this.shuffleOptions = shuffleOptions; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public boolean isShowScoreImmediately() { return showScoreImmediately; }
        public void setShowScoreImmediately(boolean showScoreImmediately) { this.showScoreImmediately = showScoreImmediately; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public List<QuestionRequest> getQuestions() { return questions; }
        public void setQuestions(List<QuestionRequest> questions) { this.questions = questions; }
    }

    public static class OptionDto {
        private Long id;
        private String optionLabel;
        private String content;
        private Boolean correct; // Giao vien xem thi co, hoc sinh thi null

        public OptionDto() {}
        public OptionDto(Long id, String optionLabel, String content, Boolean correct) {
            this.id = id;
            this.optionLabel = optionLabel;
            this.content = content;
            this.correct = correct;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getOptionLabel() { return optionLabel; }
        public void setOptionLabel(String optionLabel) { this.optionLabel = optionLabel; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Boolean getCorrect() { return correct; }
        public void setCorrect(Boolean correct) { this.correct = correct; }
    }

    public static class QuestionDto {
        private Long id;
        private int questionOrder;
        private String content;
        private BigDecimal score;
        private String explanation;
        private List<OptionDto> options;

        public QuestionDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public int getQuestionOrder() { return questionOrder; }
        public void setQuestionOrder(int questionOrder) { this.questionOrder = questionOrder; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public List<OptionDto> getOptions() { return options; }
        public void setOptions(List<OptionDto> options) { this.options = options; }
    }

    public static class ExamResponse {
        private Long id;
        private Long classId;
        private String title;
        private String description;
        private int durationMinutes;
        private Instant startTime;
        private Instant endTime;
        private int maxViolations;
        private boolean enableProctoring;
        private boolean showScoreImmediately;
        private String status;
        private int questionCount;
        private String attemptStatus; // NULL, IN_PROGRESS, SUBMITTED
        private BigDecimal myScore;
        private Instant reviewAvailableAt;
        private boolean canReview;

        public ExamResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public boolean isShowScoreImmediately() { return showScoreImmediately; }
        public void setShowScoreImmediately(boolean showScoreImmediately) { this.showScoreImmediately = showScoreImmediately; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public int getQuestionCount() { return questionCount; }
        public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
        public String getAttemptStatus() { return attemptStatus; }
        public void setAttemptStatus(String attemptStatus) { this.attemptStatus = attemptStatus; }
        public BigDecimal getMyScore() { return myScore; }
        public void setMyScore(BigDecimal myScore) { this.myScore = myScore; }
        public Instant getReviewAvailableAt() { return reviewAvailableAt; }
        public void setReviewAvailableAt(Instant reviewAvailableAt) { this.reviewAvailableAt = reviewAvailableAt; }
        public boolean isCanReview() { return canReview; }
        public void setCanReview(boolean canReview) { this.canReview = canReview; }
    }

    public static class ExamStartResponse {
        private Long attemptId;
        private Long examId;
        private Long classId;
        private String title;
        private int durationMinutes;
        private Instant startedAt;
        private Instant serverTime;
        private long remainingSeconds;
        private int maxViolations;
        private int currentViolations;
        private boolean enableProctoring;
        private List<QuestionDto> questions;
        private Map<Long, Long> savedAnswers; // questionId -> selectedOptionId

        public ExamStartResponse() {}

        public Long getAttemptId() { return attemptId; }
        public void setAttemptId(Long attemptId) { this.attemptId = attemptId; }
        public Long getExamId() { return examId; }
        public void setExamId(Long examId) { this.examId = examId; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public Instant getStartedAt() { return startedAt; }
        public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
        public Instant getServerTime() { return serverTime; }
        public void setServerTime(Instant serverTime) { this.serverTime = serverTime; }
        public long getRemainingSeconds() { return remainingSeconds; }
        public void setRemainingSeconds(long remainingSeconds) { this.remainingSeconds = remainingSeconds; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public int getCurrentViolations() { return currentViolations; }
        public void setCurrentViolations(int currentViolations) { this.currentViolations = currentViolations; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public List<QuestionDto> getQuestions() { return questions; }
        public void setQuestions(List<QuestionDto> questions) { this.questions = questions; }
        public Map<Long, Long> getSavedAnswers() { return savedAnswers; }
        public void setSavedAnswers(Map<Long, Long> savedAnswers) { this.savedAnswers = savedAnswers; }
    }

    public static class SaveDraftRequest {
        private Long questionId;
        private Long selectedOptionId;

        public Long getQuestionId() { return questionId; }
        public void setQuestionId(Long questionId) { this.questionId = questionId; }
        public Long getSelectedOptionId() { return selectedOptionId; }
        public void setSelectedOptionId(Long selectedOptionId) { this.selectedOptionId = selectedOptionId; }
    }

    public static class ViolationReportRequest {
        @NotBlank(message = "Loai vi pham khong duoc de trong")
        private String violationType;
        private String details;

        public String getViolationType() { return violationType; }
        public void setViolationType(String violationType) { this.violationType = violationType; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
    }

    public static class ViolationEventResponse {
        private Long attemptId;
        private Long studentId;
        private String studentName;
        private String violationType;
        private String details;
        private int currentViolationsCount;
        private int maxViolations;
        private boolean autoSubmitted;
        private Instant occurredAt;

        public ViolationEventResponse() {}

        public Long getAttemptId() { return attemptId; }
        public void setAttemptId(Long attemptId) { this.attemptId = attemptId; }
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getViolationType() { return violationType; }
        public void setViolationType(String violationType) { this.violationType = violationType; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
        public int getCurrentViolationsCount() { return currentViolationsCount; }
        public void setCurrentViolationsCount(int currentViolationsCount) { this.currentViolationsCount = currentViolationsCount; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public boolean isAutoSubmitted() { return autoSubmitted; }
        public void setAutoSubmitted(boolean autoSubmitted) { this.autoSubmitted = autoSubmitted; }
        public Instant getOccurredAt() { return occurredAt; }
        public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    }

    public static class StudentAttemptDetail {
        private Long attemptId;
        private Long studentId;
        private String studentName;
        private String studentEmail;
        private BigDecimal totalScore;
        private Integer correctCount;
        private Integer wrongCount;
        private Integer unansweredCount;
        private int violationsCount;
        private String status;
        private Instant startedAt;
        private Instant submittedAt;
        private List<ViolationItem> violations;

        public StudentAttemptDetail() {}

        public Long getAttemptId() { return attemptId; }
        public void setAttemptId(Long attemptId) { this.attemptId = attemptId; }
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public String getStudentEmail() { return studentEmail; }
        public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
        public BigDecimal getTotalScore() { return totalScore; }
        public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
        public Integer getCorrectCount() { return correctCount; }
        public void setCorrectCount(Integer correctCount) { this.correctCount = correctCount; }
        public Integer getWrongCount() { return wrongCount; }
        public void setWrongCount(Integer wrongCount) { this.wrongCount = wrongCount; }
        public Integer getUnansweredCount() { return unansweredCount; }
        public void setUnansweredCount(Integer unansweredCount) { this.unansweredCount = unansweredCount; }
        public int getViolationsCount() { return violationsCount; }
        public void setViolationsCount(int violationsCount) { this.violationsCount = violationsCount; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Instant getStartedAt() { return startedAt; }
        public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
        public Instant getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
        public List<ViolationItem> getViolations() { return violations; }
        public void setViolations(List<ViolationItem> violations) { this.violations = violations; }
    }

    public static class ViolationItem {
        private String type;
        private String details;
        private Instant occurredAt;

        public ViolationItem() {}
        public ViolationItem(String type, String details, Instant occurredAt) {
            this.type = type;
            this.details = details;
            this.occurredAt = occurredAt;
        }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
        public Instant getOccurredAt() { return occurredAt; }
        public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    }

    public static class QuestionStatItem {
        private Long questionId;
        private int questionOrder;
        private String content;
        private int totalAnswers;
        private int correctAnswers;
        private double correctPercentage;

        public QuestionStatItem() {}

        public Long getQuestionId() { return questionId; }
        public void setQuestionId(Long questionId) { this.questionId = questionId; }
        public int getQuestionOrder() { return questionOrder; }
        public void setQuestionOrder(int questionOrder) { this.questionOrder = questionOrder; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public int getTotalAnswers() { return totalAnswers; }
        public void setTotalAnswers(int totalAnswers) { this.totalAnswers = totalAnswers; }
        public int getCorrectAnswers() { return correctAnswers; }
        public void setCorrectAnswers(int correctAnswers) { this.correctAnswers = correctAnswers; }
        public double getCorrectPercentage() { return correctPercentage; }
        public void setCorrectPercentage(double correctPercentage) { this.correctPercentage = correctPercentage; }
    }

    public static class ExamStatisticsResponse {
        private Long examId;
        private Long classId;
        private String title;
        private int totalAttempts;
        private int submittedCount;
        private double averageScore;
        private double highestScore;
        private double lowestScore;
        private double passRate; // Diem >= 5.0
        private Map<String, Integer> scoreDistribution; // "0-2", "2-4", "4-6", "6-8", "8-10"
        private List<QuestionStatItem> questionStats;
        private List<StudentAttemptDetail> studentAttempts;

        public ExamStatisticsResponse() {}

        public Long getExamId() { return examId; }
        public void setExamId(Long examId) { this.examId = examId; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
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
        public List<QuestionStatItem> getQuestionStats() { return questionStats; }
        public void setQuestionStats(List<QuestionStatItem> questionStats) { this.questionStats = questionStats; }
        public List<StudentAttemptDetail> getStudentAttempts() { return studentAttempts; }
        public void setStudentAttempts(List<StudentAttemptDetail> studentAttempts) { this.studentAttempts = studentAttempts; }
    }

    public static class QuestionReviewDto {
        private Long id;
        private int questionOrder;
        private String content;
        private BigDecimal score;
        private String explanation;
        private Long selectedOptionId;
        private Long correctOptionId;
        private boolean correct;
        private List<OptionDto> options;

        public QuestionReviewDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public int getQuestionOrder() { return questionOrder; }
        public void setQuestionOrder(int questionOrder) { this.questionOrder = questionOrder; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public Long getSelectedOptionId() { return selectedOptionId; }
        public void setSelectedOptionId(Long selectedOptionId) { this.selectedOptionId = selectedOptionId; }
        public Long getCorrectOptionId() { return correctOptionId; }
        public void setCorrectOptionId(Long correctOptionId) { this.correctOptionId = correctOptionId; }
        public boolean isCorrect() { return correct; }
        public void setCorrect(boolean correct) { this.correct = correct; }
        public List<OptionDto> getOptions() { return options; }
        public void setOptions(List<OptionDto> options) { this.options = options; }
    }

    public static class ExamReviewResponse {
        private Long examId;
        private String title;
        private BigDecimal totalScore;
        private Integer correctCount;
        private Integer wrongCount;
        private Integer unansweredCount;
        private Instant submittedAt;
        private List<QuestionReviewDto> questions;

        public ExamReviewResponse() {}

        public Long getExamId() { return examId; }
        public void setExamId(Long examId) { this.examId = examId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public BigDecimal getTotalScore() { return totalScore; }
        public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
        public Integer getCorrectCount() { return correctCount; }
        public void setCorrectCount(Integer correctCount) { this.correctCount = correctCount; }
        public Integer getWrongCount() { return wrongCount; }
        public void setWrongCount(Integer wrongCount) { this.wrongCount = wrongCount; }
        public Integer getUnansweredCount() { return unansweredCount; }
        public void setUnansweredCount(Integer unansweredCount) { this.unansweredCount = unansweredCount; }
        public Instant getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
        public List<QuestionReviewDto> getQuestions() { return questions; }
        public void setQuestions(List<QuestionReviewDto> questions) { this.questions = questions; }
    }

    public static class TeacherExamDetailResponse {
        private Long id;
        private Long classId;
        private String title;
        private String description;
        private int durationMinutes;
        private Instant startTime;
        private Instant endTime;
        private boolean shuffleQuestions;
        private boolean shuffleOptions;
        private int maxViolations;
        private boolean enableProctoring;
        private boolean showScoreImmediately;
        private String status;
        private List<QuestionDto> questions;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public Instant getStartTime() { return startTime; }
        public void setStartTime(Instant startTime) { this.startTime = startTime; }
        public Instant getEndTime() { return endTime; }
        public void setEndTime(Instant endTime) { this.endTime = endTime; }
        public boolean isShuffleQuestions() { return shuffleQuestions; }
        public void setShuffleQuestions(boolean shuffleQuestions) { this.shuffleQuestions = shuffleQuestions; }
        public boolean isShuffleOptions() { return shuffleOptions; }
        public void setShuffleOptions(boolean shuffleOptions) { this.shuffleOptions = shuffleOptions; }
        public int getMaxViolations() { return maxViolations; }
        public void setMaxViolations(int maxViolations) { this.maxViolations = maxViolations; }
        public boolean isEnableProctoring() { return enableProctoring; }
        public void setEnableProctoring(boolean enableProctoring) { this.enableProctoring = enableProctoring; }
        public boolean isShowScoreImmediately() { return showScoreImmediately; }
        public void setShowScoreImmediately(boolean showScoreImmediately) { this.showScoreImmediately = showScoreImmediately; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public List<QuestionDto> getQuestions() { return questions; }
        public void setQuestions(List<QuestionDto> questions) { this.questions = questions; }
    }
}
