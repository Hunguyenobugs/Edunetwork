package com.network.project.service;

import com.network.project.dto.ExamDto;
import com.network.project.entity.*;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ForbiddenException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExamService {

    private static final Logger log = LoggerFactory.getLogger(ExamService.class);

    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamOptionRepository examOptionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamAnswerRepository examAnswerRepository;
    private final ExamViolationRepository examViolationRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final ExamGradingService examGradingService;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationService notificationService;

    public ExamService(
            ExamRepository examRepository,
            ExamQuestionRepository examQuestionRepository,
            ExamOptionRepository examOptionRepository,
            ExamAttemptRepository examAttemptRepository,
            ExamAnswerRepository examAnswerRepository,
            ExamViolationRepository examViolationRepository,
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            ExamGradingService examGradingService,
            SimpMessagingTemplate messagingTemplate,
            NotificationService notificationService
    ) {
        this.examRepository = examRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examOptionRepository = examOptionRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examAnswerRepository = examAnswerRepository;
        this.examViolationRepository = examViolationRepository;
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.examGradingService = examGradingService;
        this.messagingTemplate = messagingTemplate;
        this.notificationService = notificationService;
    }

    @Transactional
    public ExamDto.ExamResponse createExam(User teacher, ExamDto.CreateExamRequest request) {
        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        if (!classRoom.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chi giao vien phu trach moi co quyen tao de thi cho lop nay");
        }

        if (request.getQuestions() == null || request.getQuestions().isEmpty()) {
            throw new BadRequestException("De thi phai co it nhat mot cau hoi");
        }

        Exam exam = new Exam();
        exam.setClassRoom(classRoom);
        exam.setTeacher(teacher);
        exam.setTitle(request.getTitle().trim());
        exam.setDescription(request.getDescription());
        exam.setDurationMinutes(request.getDurationMinutes() > 0 ? request.getDurationMinutes() : 45);
        exam.setStartTime(request.getStartTime() != null ? request.getStartTime() : Instant.now());
        exam.setEndTime(request.getEndTime() != null ? request.getEndTime() : Instant.now().plus(7, ChronoUnit.DAYS));
        exam.setShuffleQuestions(request.isShuffleQuestions());
        exam.setShuffleOptions(request.isShuffleOptions());
        exam.setMaxViolations(request.getMaxViolations() > 0 ? request.getMaxViolations() : 3);
        exam.setEnableProctoring(request.isEnableProctoring());
        exam.setShowScoreImmediately(request.isShowScoreImmediately());
        exam.setStatus(request.getStatus() != null ? request.getStatus() : "PUBLISHED");

        Exam savedExam = examRepository.save(exam);

        int qOrder = 1;
        for (ExamDto.QuestionRequest qr : request.getQuestions()) {
            ExamQuestion question = new ExamQuestion();
            question.setExam(savedExam);
            question.setQuestionOrder(qOrder++);
            question.setContent(qr.getContent().trim());
            question.setScore(qr.getScore() != null ? qr.getScore() : BigDecimal.valueOf(1.00));
            question.setExplanation(qr.getExplanation());
            ExamQuestion savedQuestion = examQuestionRepository.save(question);

            if (qr.getOptions() != null) {
                for (ExamDto.OptionRequest opr : qr.getOptions()) {
                    ExamOption option = new ExamOption(savedQuestion, opr.getOptionLabel(), opr.getContent().trim(), opr.isCorrect());
                    examOptionRepository.save(option);
                }
            }
        }

        // Notify students in the classroom
        try {
            List<ClassMember> members = classMemberRepository.findByClassRoom(classRoom);
            for (ClassMember member : members) {
                if (!member.getStudent().getId().equals(teacher.getId())) {
                    notificationService.sendNotification(
                            member.getStudent(),
                            "Kỳ thi mới: " + savedExam.getTitle(),
                            "Lớp " + classRoom.getName() + " có đề thi mới: " + savedExam.getTitle() + " (" + savedExam.getDurationMinutes() + " phút)",
                            "/pages/exam-take.html?id=" + savedExam.getId() + "&classId=" + classRoom.getId()
                    );
                }
            }
        } catch (Exception e) {
            log.error("Failed to send exam notifications", e);
        }

        return mapToExamResponse(savedExam, null);
    }

    @Transactional(readOnly = true)
    public List<ExamDto.ExamResponse> getExamsByClass(User user, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;

        List<Exam> exams;
        if (isTeacher) {
            exams = examRepository.findByClassRoomOrderByCreatedAtDesc(classRoom);
        } else {
            exams = examRepository.findByClassRoomAndStatusOrderByCreatedAtDesc(classRoom, "PUBLISHED");
        }

        return exams.stream().map(e -> {
            ExamAttempt myAttempt = isTeacher ? null : examAttemptRepository.findByExamAndStudent(e, user).orElse(null);
            return mapToExamResponse(e, myAttempt);
        }).toList();
    }

    @Transactional
    public ExamDto.ExamStartResponse startOrResumeExam(User student, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay de thi"));

        ClassRoom classRoom = exam.getClassRoom();
        if (!classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new ForbiddenException("Ban khong thuoc lop hoc nay de tham gia thi");
        }

        Instant now = Instant.now();
        if ("CLOSED".equalsIgnoreCase(exam.getStatus()) || now.isAfter(exam.getEndTime())) {
            throw new BadRequestException("Ky thi da ket thuc");
        }

        if (now.isBefore(exam.getStartTime())) {
            throw new BadRequestException("Ky thi chua den gio bat dau");
        }

        Optional<ExamAttempt> existingOpt = examAttemptRepository.findByExamAndStudent(exam, student);
        ExamAttempt attempt;

        if (existingOpt.isPresent()) {
            attempt = existingOpt.get();
            if (!"IN_PROGRESS".equalsIgnoreCase(attempt.getStatus())) {
                throw new BadRequestException("Ban da nop bai cho de thi nay roi, khong the lam lai");
            }
        } else {
            attempt = new ExamAttempt();
            attempt.setExam(exam);
            attempt.setStudent(student);
            attempt.setStartedAt(now);
            attempt.setStatus("IN_PROGRESS");
            attempt.setViolationsCount(0);
            attempt = examAttemptRepository.save(attempt);
        }

        // Tinh toan thoi gian con lai chuan xac theo gio SERVER
        Instant deadline = attempt.getStartedAt().plus(exam.getDurationMinutes(), ChronoUnit.MINUTES);
        if (exam.getEndTime().isBefore(deadline)) {
            deadline = exam.getEndTime();
        }

        long remainingSeconds = Duration.between(now, deadline).getSeconds();
        if (remainingSeconds <= 0) {
            // Da qua gio, tu dong nop
            examGradingService.gradeAttempt(attempt, "AUTO_SUBMITTED_TIMEOUT");
            throw new BadRequestException("Thoi gian lam bai da ket thuc");
        }

        // Lay danh sach cau hoi
        List<ExamQuestion> questions = examQuestionRepository.findByExamOrderByQuestionOrderAsc(exam);
        if (exam.isShuffleQuestions()) {
            Collections.shuffle(questions, new Random(attempt.getId())); // Hat giong co dinh theo attempt de khong bi xao moi lan F5
        }

        List<ExamDto.QuestionDto> questionDtos = new ArrayList<>();
        for (ExamQuestion q : questions) {
            ExamDto.QuestionDto qd = new ExamDto.QuestionDto();
            qd.setId(q.getId());
            qd.setQuestionOrder(q.getQuestionOrder());
            qd.setContent(q.getContent());
            qd.setScore(q.getScore());

            List<ExamOption> options = examOptionRepository.findByQuestionOrderByOptionLabelAsc(q);
            if (exam.isShuffleOptions()) {
                Collections.shuffle(options, new Random(attempt.getId() + q.getId()));
            }

            List<ExamDto.OptionDto> optionDtos = options.stream().map(o -> new ExamDto.OptionDto(
                    o.getId(), o.getOptionLabel(), o.getContent(), null // TUYET DOI KHONG LO IS_CORRECT CHO HOC SINH
            )).toList();
            qd.setOptions(optionDtos);
            questionDtos.add(qd);
        }

        // Lay cac dap an da luu nhap truoc do
        List<ExamAnswer> savedAnswers = examAnswerRepository.findByAttempt(attempt);
        Map<Long, Long> answerMap = savedAnswers.stream()
                .filter(a -> a.getSelectedOption() != null)
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), a -> a.getSelectedOption().getId(), (k1, k2) -> k1));

        ExamDto.ExamStartResponse response = new ExamDto.ExamStartResponse();
        response.setAttemptId(attempt.getId());
        response.setExamId(exam.getId());
        response.setClassId(exam.getClassRoom().getId());
        response.setTitle(exam.getTitle());
        response.setDurationMinutes(exam.getDurationMinutes());
        response.setStartedAt(attempt.getStartedAt());
        response.setServerTime(now);
        response.setRemainingSeconds(remainingSeconds);
        response.setMaxViolations(exam.getMaxViolations());
        response.setCurrentViolations(attempt.getViolationsCount());
        response.setEnableProctoring(exam.isEnableProctoring());
        response.setQuestions(questionDtos);
        response.setSavedAnswers(answerMap);

        return response;
    }

    @Transactional
    public void saveDraftAnswer(User student, Long examId, ExamDto.SaveDraftRequest request) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay de thi"));

        ExamAttempt attempt = examAttemptRepository.findByExamAndStudent(exam, student)
                .orElseThrow(() -> new BadRequestException("Phien lam bai khong ton tai"));

        if (!"IN_PROGRESS".equalsIgnoreCase(attempt.getStatus())) {
            throw new BadRequestException("Bai thi da duoc nop hoac da het han");
        }

        ExamQuestion question = examQuestionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay cau hoi"));

        ExamOption option = null;
        if (request.getSelectedOptionId() != null) {
            option = examOptionRepository.findById(request.getSelectedOptionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay dap an"));
        }

        Optional<ExamAnswer> existing = examAnswerRepository.findByAttemptAndQuestion(attempt, question);
        if (existing.isPresent()) {
            ExamAnswer ea = existing.get();
            ea.setSelectedOption(option);
            ea.setUpdatedAt(Instant.now());
            examAnswerRepository.save(ea);
        } else {
            ExamAnswer ea = new ExamAnswer(attempt, question, option);
            examAnswerRepository.save(ea);
        }
    }

    @Transactional
    public ExamDto.ViolationEventResponse recordViolation(User student, Long examId, ExamDto.ViolationReportRequest request) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay de thi"));

        ExamAttempt attempt = examAttemptRepository.findByExamAndStudent(exam, student)
                .orElseThrow(() -> new BadRequestException("Phien lam bai khong ton tai"));

        if (!"IN_PROGRESS".equalsIgnoreCase(attempt.getStatus())) {
            throw new BadRequestException("Bai thi da ket thuc");
        }

        // Ghi nhan vi pham
        ExamViolation violation = new ExamViolation(attempt, request.getViolationType(), request.getDetails());
        examViolationRepository.save(violation);

        int newViolationCount = attempt.getViolationsCount() + 1;
        attempt.setViolationsCount(newViolationCount);

        boolean autoSubmitted = false;
        if (newViolationCount >= exam.getMaxViolations()) {
            log.warn("Thi sinh {} da dat nguong vi pham toi da ({}/{}). He thong tu dong nop bai.",
                    student.getEmail(), newViolationCount, exam.getMaxViolations());
            examGradingService.gradeAttempt(attempt, "AUTO_SUBMITTED_VIOLATION");
            autoSubmitted = true;
        } else {
            examAttemptRepository.save(attempt);
        }

        ExamDto.ViolationEventResponse event = new ExamDto.ViolationEventResponse();
        event.setAttemptId(attempt.getId());
        event.setStudentId(student.getId());
        event.setStudentName(student.getFullName());
        event.setViolationType(request.getViolationType());
        event.setDetails(request.getDetails());
        event.setCurrentViolationsCount(newViolationCount);
        event.setMaxViolations(exam.getMaxViolations());
        event.setAutoSubmitted(autoSubmitted);
        event.setOccurredAt(violation.getOccurredAt());

        // Day su kien vi pham thoi gian thuc ve cho giao vien qua STOMP WebSocket
        messagingTemplate.convertAndSend("/topic/exam." + exam.getId() + ".violations", event);

        return event;
    }

    @Transactional
    public ExamDto.ExamResponse submitExam(User student, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay de thi"));

        ExamAttempt attempt = examAttemptRepository.findByExamAndStudent(exam, student)
                .orElseThrow(() -> new BadRequestException("Phien lam bai khong ton tai"));

        if (!"IN_PROGRESS".equalsIgnoreCase(attempt.getStatus())) {
            throw new BadRequestException("Bai thi da duoc nop truoc do");
        }

        ExamAttempt graded = examGradingService.gradeAttempt(attempt, "SUBMITTED");
        return mapToExamResponse(exam, graded);
    }

    @Transactional(readOnly = true)
    public ExamDto.ExamStatisticsResponse getExamStatistics(User teacher, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay de thi"));

        if (!exam.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Ban khong co quyen xem thong ke cua de thi nay");
        }

        List<ExamAttempt> attempts = examAttemptRepository.findByExamOrderByTotalScoreDesc(exam);
        List<ExamQuestion> questions = examQuestionRepository.findByExamOrderByQuestionOrderAsc(exam);

        int totalAttempts = attempts.size();
        List<ExamAttempt> submittedList = attempts.stream()
                .filter(a -> !"IN_PROGRESS".equalsIgnoreCase(a.getStatus()) && a.getTotalScore() != null)
                .toList();

        double averageScore = submittedList.stream()
                .mapToDouble(a -> a.getTotalScore().doubleValue())
                .average()
                .orElse(0.0);

        double highestScore = submittedList.stream()
                .mapToDouble(a -> a.getTotalScore().doubleValue())
                .max()
                .orElse(0.0);

        double lowestScore = submittedList.stream()
                .mapToDouble(a -> a.getTotalScore().doubleValue())
                .min()
                .orElse(0.0);

        long passCount = submittedList.stream()
                .filter(a -> a.getTotalScore().doubleValue() >= 5.0)
                .count();

        double passRate = submittedList.isEmpty() ? 0.0 : (passCount * 100.0 / submittedList.size());

        // Tinh pho diem 5 muc: 0-2, 2-4, 4-6, 6-8, 8-10
        Map<String, Integer> scoreDist = new LinkedHashMap<>();
        scoreDist.put("0-2", 0);
        scoreDist.put("2-4", 0);
        scoreDist.put("4-6", 0);
        scoreDist.put("6-8", 0);
        scoreDist.put("8-10", 0);

        for (ExamAttempt a : submittedList) {
            double s = a.getTotalScore().doubleValue();
            if (s < 2.0) scoreDist.put("0-2", scoreDist.get("0-2") + 1);
            else if (s < 4.0) scoreDist.put("2-4", scoreDist.get("2-4") + 1);
            else if (s < 6.0) scoreDist.put("4-6", scoreDist.get("4-6") + 1);
            else if (s < 8.0) scoreDist.put("6-8", scoreDist.get("6-8") + 1);
            else scoreDist.put("8-10", scoreDist.get("8-10") + 1);
        }

        // Tinh ty le dung cua tung cau hoi
        List<ExamDto.QuestionStatItem> qStats = new ArrayList<>();
        for (ExamQuestion q : questions) {
            ExamDto.QuestionStatItem item = new ExamDto.QuestionStatItem();
            item.setQuestionId(q.getId());
            item.setQuestionOrder(q.getQuestionOrder());
            item.setContent(q.getContent());

            int totalAnswers = 0;
            int correctAnswers = 0;

            for (ExamAttempt a : submittedList) {
                Optional<ExamAnswer> ea = examAnswerRepository.findByAttemptAndQuestion(a, q);
                if (ea.isPresent() && ea.get().getSelectedOption() != null) {
                    totalAnswers++;
                    if (ea.get().getSelectedOption().isCorrect()) {
                        correctAnswers++;
                    }
                }
            }

            item.setTotalAnswers(totalAnswers);
            item.setCorrectAnswers(correctAnswers);
            item.setCorrectPercentage(totalAnswers == 0 ? 0.0 : Math.round(correctAnswers * 1000.0 / totalAnswers) / 10.0);
            qStats.add(item);
        }

        // Danh sach chi tiet tung hoc sinh
        List<ExamDto.StudentAttemptDetail> studentDetails = attempts.stream().map(a -> {
            ExamDto.StudentAttemptDetail sd = new ExamDto.StudentAttemptDetail();
            sd.setAttemptId(a.getId());
            sd.setStudentId(a.getStudent().getId());
            sd.setStudentName(a.getStudent().getFullName());
            sd.setStudentEmail(a.getStudent().getEmail());
            sd.setTotalScore(a.getTotalScore());
            sd.setCorrectCount(a.getCorrectAnswersCount());
            sd.setWrongCount(a.getWrongAnswersCount());
            sd.setUnansweredCount(a.getUnansweredCount());
            sd.setViolationsCount(a.getViolationsCount());
            sd.setStatus(a.getStatus());
            sd.setStartedAt(a.getStartedAt());
            sd.setSubmittedAt(a.getSubmittedAt());

            List<ExamViolation> vList = examViolationRepository.findByAttemptOrderByOccurredAtDesc(a);
            sd.setViolations(vList.stream().map(v -> new ExamDto.ViolationItem(
                    v.getViolationType(), v.getDetails(), v.getOccurredAt()
            )).toList());

            return sd;
        }).toList();

        ExamDto.ExamStatisticsResponse stats = new ExamDto.ExamStatisticsResponse();
        stats.setExamId(exam.getId());
        stats.setClassId(exam.getClassRoom().getId());
        stats.setTitle(exam.getTitle());
        stats.setTotalAttempts(totalAttempts);
        stats.setSubmittedCount(submittedList.size());
        stats.setAverageScore(Math.round(averageScore * 100.0) / 100.0);
        stats.setHighestScore(highestScore);
        stats.setLowestScore(lowestScore);
        stats.setPassRate(Math.round(passRate * 10.0) / 10.0);
        stats.setScoreDistribution(scoreDist);
        stats.setQuestionStats(qStats);
        stats.setStudentAttempts(studentDetails);

        return stats;
    }

    @Transactional(readOnly = true)
    public String exportExamResultsCsv(User teacher, Long examId) {
        ExamDto.ExamStatisticsResponse stats = getExamStatistics(teacher, examId);
        StringBuilder sb = new StringBuilder();
        sb.append("STT,Ho va Ten,Email,Trang Thai,Diem So,So Cau Dung,So Cau Sai,So Cau Bo Trong,So Lan Vi Pham,Thoi Gian Nop\n");

        int stt = 1;
        for (ExamDto.StudentAttemptDetail s : stats.getStudentAttempts()) {
            sb.append(stt++).append(",")
                    .append("\"").append(s.getStudentName()).append("\",")
                    .append("\"").append(s.getStudentEmail()).append("\",")
                    .append("\"").append(s.getStatus()).append("\",")
                    .append(s.getTotalScore() != null ? s.getTotalScore() : "").append(",")
                    .append(s.getCorrectCount() != null ? s.getCorrectCount() : 0).append(",")
                    .append(s.getWrongCount() != null ? s.getWrongCount() : 0).append(",")
                    .append(s.getUnansweredCount() != null ? s.getUnansweredCount() : 0).append(",")
                    .append(s.getViolationsCount()).append(",")
                    .append("\"").append(s.getSubmittedAt() != null ? s.getSubmittedAt().toString() : "").append("\"\n");
        }

        return sb.toString();
    }

    @Transactional(readOnly = true)
    public ExamDto.TeacherExamDetailResponse getTeacherExamDetail(User teacher, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề thi"));

        boolean isOwner = exam.getClassRoom().getTeacher().getId().equals(teacher.getId())
                || exam.getTeacher().getId().equals(teacher.getId())
                || teacher.getRole() == Role.ADMIN;
        if (!isOwner) {
            throw new ForbiddenException("Chỉ giáo viên phụ trách lớp mới có quyền xem lại đề thi");
        }

        List<ExamQuestion> questions = examQuestionRepository.findByExamOrderByQuestionOrderAsc(exam);
        List<ExamDto.QuestionDto> qDtos = questions.stream().map(q -> {
            ExamDto.QuestionDto qd = new ExamDto.QuestionDto();
            qd.setId(q.getId());
            qd.setQuestionOrder(q.getQuestionOrder());
            qd.setContent(q.getContent());
            qd.setScore(q.getScore());
            qd.setExplanation(q.getExplanation());
            List<ExamOption> opts = examOptionRepository.findByQuestionOrderByOptionLabelAsc(q);
            qd.setOptions(opts.stream().map(o -> new ExamDto.OptionDto(
                    o.getId(), o.getOptionLabel(), o.getContent(), o.isCorrect()
            )).toList());
            return qd;
        }).toList();

        ExamDto.TeacherExamDetailResponse res = new ExamDto.TeacherExamDetailResponse();
        res.setId(exam.getId());
        res.setClassId(exam.getClassRoom().getId());
        res.setTitle(exam.getTitle());
        res.setDescription(exam.getDescription());
        res.setDurationMinutes(exam.getDurationMinutes());
        res.setStartTime(exam.getStartTime());
        res.setEndTime(exam.getEndTime());
        res.setShuffleQuestions(exam.isShuffleQuestions());
        res.setShuffleOptions(exam.isShuffleOptions());
        res.setMaxViolations(exam.getMaxViolations());
        res.setEnableProctoring(exam.isEnableProctoring());
        res.setShowScoreImmediately(exam.isShowScoreImmediately());
        res.setStatus(exam.getStatus());
        res.setQuestions(qDtos);
        return res;
    }

    @Transactional(readOnly = true)
    public ExamDto.ExamReviewResponse getMyExamReview(User student, Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề thi"));

        ExamAttempt attempt = examAttemptRepository.findByExamAndStudent(exam, student)
                .orElseThrow(() -> new BadRequestException("Bạn chưa tham gia kỳ thi này"));

        if ("IN_PROGRESS".equalsIgnoreCase(attempt.getStatus())) {
            throw new BadRequestException("Bạn chưa nộp bài thi này");
        }

        Instant reviewAvailableAt = exam.getEndTime().plus(exam.getDurationMinutes(), ChronoUnit.MINUTES);
        if (Instant.now().isBefore(reviewAvailableAt)) {
            throw new ForbiddenException("Chỉ có thể xem câu đúng/sai sau khi hết thời gian đóng đề cộng thời gian làm bài");
        }

        List<ExamQuestion> questions = examQuestionRepository.findByExamOrderByQuestionOrderAsc(exam);
        List<ExamAnswer> answers = examAnswerRepository.findByAttempt(attempt);
        Map<Long, ExamAnswer> answerByQuestionId = answers.stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), a -> a, (a1, a2) -> a1));

        int correctCount = 0;
        int wrongCount = 0;
        int unansweredCount = 0;

        List<ExamDto.QuestionReviewDto> reviewQuestions = new ArrayList<>();
        for (ExamQuestion q : questions) {
            List<ExamOption> options = examOptionRepository.findByQuestionOrderByOptionLabelAsc(q);
            Long correctOptionId = options.stream()
                    .filter(ExamOption::isCorrect)
                    .map(ExamOption::getId)
                    .findFirst()
                    .orElse(null);

            ExamAnswer ans = answerByQuestionId.get(q.getId());
            Long selectedOptionId = (ans != null && ans.getSelectedOption() != null)
                    ? ans.getSelectedOption().getId()
                    : null;
            boolean isCorrect = selectedOptionId != null && selectedOptionId.equals(correctOptionId);

            if (selectedOptionId == null) {
                unansweredCount++;
            } else if (isCorrect) {
                correctCount++;
            } else {
                wrongCount++;
            }

            ExamDto.QuestionReviewDto qd = new ExamDto.QuestionReviewDto();
            qd.setId(q.getId());
            qd.setQuestionOrder(q.getQuestionOrder());
            qd.setContent(q.getContent());
            qd.setScore(q.getScore());
            qd.setExplanation(q.getExplanation());
            qd.setSelectedOptionId(selectedOptionId);
            qd.setCorrectOptionId(correctOptionId);
            qd.setCorrect(isCorrect);
            qd.setOptions(options.stream().map(o -> new ExamDto.OptionDto(
                    o.getId(), o.getOptionLabel(), o.getContent(), o.isCorrect()
            )).toList());
            reviewQuestions.add(qd);
        }

        ExamDto.ExamReviewResponse response = new ExamDto.ExamReviewResponse();
        response.setExamId(exam.getId());
        response.setTitle(exam.getTitle());
        response.setTotalScore(attempt.getTotalScore());
        response.setCorrectCount(correctCount);
        response.setWrongCount(wrongCount);
        response.setUnansweredCount(unansweredCount);
        response.setSubmittedAt(attempt.getSubmittedAt());
        response.setQuestions(reviewQuestions);
        return response;
    }

    private ExamDto.ExamResponse mapToExamResponse(Exam exam, ExamAttempt attempt) {
        ExamDto.ExamResponse res = new ExamDto.ExamResponse();
        res.setId(exam.getId());
        res.setClassId(exam.getClassRoom().getId());
        res.setTitle(exam.getTitle());
        res.setDescription(exam.getDescription());
        res.setDurationMinutes(exam.getDurationMinutes());
        res.setStartTime(exam.getStartTime());
        res.setEndTime(exam.getEndTime());
        res.setMaxViolations(exam.getMaxViolations());
        res.setEnableProctoring(exam.isEnableProctoring());
        res.setShowScoreImmediately(exam.isShowScoreImmediately());
        res.setStatus(exam.getStatus());
        res.setQuestionCount(examQuestionRepository.findByExamOrderByQuestionOrderAsc(exam).size());

        Instant reviewAvailableAt = exam.getEndTime().plus(exam.getDurationMinutes(), ChronoUnit.MINUTES);
        res.setReviewAvailableAt(reviewAvailableAt);

        if (attempt != null) {
            res.setAttemptStatus(attempt.getStatus());
            boolean isSubmitted = !"IN_PROGRESS".equalsIgnoreCase(attempt.getStatus());
            res.setCanReview(isSubmitted && !Instant.now().isBefore(reviewAvailableAt));
            if (exam.isShowScoreImmediately() || "CLOSED".equalsIgnoreCase(exam.getStatus()) || !Instant.now().isBefore(reviewAvailableAt)) {
                res.setMyScore(attempt.getTotalScore());
            }
        }

        return res;
    }
}
