package com.network.project.service;

import com.network.project.dto.CodeJudgeDto;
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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

@Service
public class CodeJudgeService {

    private static final Logger log = LoggerFactory.getLogger(CodeJudgeService.class);
    private static final int MAX_OUTPUT_BYTES = 64 * 1024;
    private static final ExecutorService JUDGE_EXECUTOR = Executors.newFixedThreadPool(2);

    private final CodeExamRepository codeExamRepository;
    private final CodeExamAttemptRepository codeExamAttemptRepository;
    private final CodeProblemRepository problemRepository;
    private final CodeTestCaseRepository testCaseRepository;
    private final CodeSubmissionRepository submissionRepository;
    private final CodeViolationRepository violationRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    public CodeJudgeService(
            CodeExamRepository codeExamRepository,
            CodeExamAttemptRepository codeExamAttemptRepository,
            CodeProblemRepository problemRepository,
            CodeTestCaseRepository testCaseRepository,
            CodeSubmissionRepository submissionRepository,
            CodeViolationRepository violationRepository,
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.codeExamRepository = codeExamRepository;
        this.codeExamAttemptRepository = codeExamAttemptRepository;
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.violationRepository = violationRepository;
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public CodeJudgeDto.CodeExamResponse createCodeExam(User teacher, CodeJudgeDto.CreateCodeExamRequest req) {
        ClassRoom classRoom = classRoomRepository.findById(req.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        if (!classRoom.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chỉ giáo viên phụ trách lớp mới có quyền tạo bài thi code");
        }
        if (req.getProblems() == null || req.getProblems().isEmpty()) {
            throw new BadRequestException("Bài thi code phải có ít nhất 1 bài tập lập trình");
        }

        String langs = req.getAllowedLanguages() != null && !req.getAllowedLanguages().isBlank()
                ? req.getAllowedLanguages().toUpperCase().trim()
                : "JAVA,PYTHON";
        int maxV = req.getMaxViolations() > 0 ? Math.min(req.getMaxViolations(), 20) : 3;
        Instant start = req.getStartTime() != null ? req.getStartTime() : Instant.now();
        Instant end = req.getEndTime() != null ? req.getEndTime() : Instant.now().plus(7, ChronoUnit.DAYS);

        CodeExam exam = new CodeExam();
        exam.setClassRoom(classRoom);
        exam.setTeacher(teacher);
        exam.setTitle(req.getTitle().trim());
        exam.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        exam.setAllowedLanguages(langs);
        exam.setEnableProctoring(req.isEnableProctoring());
        exam.setMaxViolations(maxV);
        exam.setStartTime(start);
        exam.setEndTime(end);
        CodeExam savedExam = codeExamRepository.save(exam);

        int pOrder = 1;
        for (CodeJudgeDto.ProblemItemRequest item : req.getProblems()) {
            if (item.getTestCases() == null || item.getTestCases().isEmpty()) {
                throw new BadRequestException("Mỗi bài code phải có ít nhất 1 test case");
            }
            CodeProblem p = new CodeProblem();
            p.setClassRoom(classRoom);
            p.setCodeExam(savedExam);
            p.setProblemOrder(pOrder++);
            p.setTeacher(teacher);
            p.setTitle(item.getTitle().trim());
            p.setDescription(item.getDescription().trim());
            p.setAllowedLanguages(langs);
            p.setTimeLimitMs(Math.max(500, Math.min(item.getTimeLimitMs(), 10000)));
            p.setMemoryLimitMb(Math.max(32, Math.min(item.getMemoryLimitMb(), 512)));
            p.setEnableProctoring(req.isEnableProctoring());
            p.setMaxViolations(maxV);
            p.setStarterCode(item.getStarterCode());
            p.setStartTime(start);
            p.setEndTime(end);
            CodeProblem savedP = problemRepository.save(p);

            int tcOrder = 1;
            for (CodeJudgeDto.TestCaseRequest tcReq : item.getTestCases()) {
                CodeTestCase tc = new CodeTestCase();
                tc.setProblem(savedP);
                tc.setTestOrder(tcOrder++);
                tc.setInputData(tcReq.getInputData() != null ? tcReq.getInputData() : "");
                tc.setExpectedOutput(tcReq.getExpectedOutput() != null ? tcReq.getExpectedOutput() : "");
                tc.setScore(tcReq.getScore() != null && tcReq.getScore().compareTo(BigDecimal.ZERO) > 0
                        ? tcReq.getScore()
                        : BigDecimal.valueOf(1.00));
                tc.setHidden(tcReq.isHidden());
                testCaseRepository.save(tc);
            }
        }

        try {
            List<ClassMember> members = classMemberRepository.findByClassRoom(classRoom);
            for (ClassMember m : members) {
                notificationService.sendNotification(
                        m.getStudent(),
                        "Bài thi code mới: " + savedExam.getTitle(),
                        "Lớp " + classRoom.getName() + " có bài thi lập trình mới (" + req.getProblems().size() + " bài)",
                        "/pages/code-exam.html?examId=" + savedExam.getId()
                );
            }
        } catch (Exception ignored) {}

        return mapCodeExam(savedExam, teacher, true, true);
    }

    @Transactional(readOnly = true)
    public List<CodeJudgeDto.CodeExamResponse> listCodeExamsByClass(User user, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, user)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        return codeExamRepository.findByClassRoomOrderByCreatedAtDesc(classRoom)
                .stream()
                .map(e -> mapCodeExam(e, user, isTeacher, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public CodeJudgeDto.CodeExamResponse getCodeExamDetail(User user, Long examId) {
        CodeExam exam = codeExamRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = exam.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, user)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        return mapCodeExam(exam, user, isTeacher, true);
    }

    @Transactional
    public CodeJudgeDto.CodeExamAttemptDto finishCodeExam(User student, Long examId) {
        CodeExam exam = codeExamRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = exam.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(student.getId()) || student.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }

        CodeExamAttempt attempt = codeExamAttemptRepository.findByCodeExamAndStudent(exam, student)
                .orElseGet(() -> {
                    CodeExamAttempt a = new CodeExamAttempt();
                    a.setCodeExam(exam);
                    a.setStudent(student);
                    return a;
                });

        List<CodeProblem> problems = problemRepository.findByCodeExamOrderByProblemOrderAsc(exam);
        BigDecimal totalBest = BigDecimal.ZERO;
        BigDecimal totalMax = BigDecimal.ZERO;
        for (CodeProblem p : problems) {
            BigDecimal pMax = testCaseRepository.findByProblemOrderByTestOrderAsc(p)
                    .stream().map(CodeTestCase::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalMax = totalMax.add(pMax);
            BigDecimal pBest = submissionRepository.findByProblemAndStudentOrderBySubmittedAtDesc(p, student)
                    .stream().map(CodeSubmission::getScore).max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
            totalBest = totalBest.add(pBest);
        }

        attempt.setTotalScore(totalBest);
        attempt.setMaxScore(totalMax);
        if (!"LOCKED_VIOLATION".equals(attempt.getStatus())) {
            attempt.setStatus("SUBMITTED");
        }
        attempt.setSubmittedAt(Instant.now());
        CodeExamAttempt saved = codeExamAttemptRepository.save(attempt);

        try {
            if (!isTeacher) {
                notificationService.sendNotification(
                        classRoom.getTeacher(),
                        "Đã nộp bài thi code: " + exam.getTitle(),
                        student.getFullName() + " vừa hoàn thành bài thi code (" + totalBest + "/" + totalMax + " điểm)",
                        "/pages/code-exam.html?examId=" + exam.getId()
                );
            }
        } catch (Exception ignored) {}

        return mapAttemptDto(saved);
    }

    @Transactional
    public CodeJudgeDto.CodeViolationResponse recordExamViolation(User student, Long examId, CodeJudgeDto.CodeViolationRequest req) {
        CodeExam exam = codeExamRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = exam.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(student.getId()) || student.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }

        CodeExamAttempt attempt = codeExamAttemptRepository.findByCodeExamAndStudent(exam, student)
                .orElseGet(() -> {
                    CodeExamAttempt a = new CodeExamAttempt();
                    a.setCodeExam(exam);
                    a.setStudent(student);
                    return a;
                });

        int newCount = attempt.getViolationsCount() + 1;
        attempt.setViolationsCount(newCount);
        boolean locked = exam.isEnableProctoring() && newCount >= exam.getMaxViolations();
        if (locked) {
            attempt.setStatus("LOCKED_VIOLATION");
            attempt.setSubmittedAt(Instant.now());
            List<CodeProblem> problems = problemRepository.findByCodeExamOrderByProblemOrderAsc(exam);
            BigDecimal totalBest = BigDecimal.ZERO;
            BigDecimal totalMax = BigDecimal.ZERO;
            for (CodeProblem p : problems) {
                totalMax = totalMax.add(testCaseRepository.findByProblemOrderByTestOrderAsc(p)
                        .stream().map(CodeTestCase::getScore).reduce(BigDecimal.ZERO, BigDecimal::add));
                totalBest = totalBest.add(submissionRepository.findByProblemAndStudentOrderBySubmittedAtDesc(p, student)
                        .stream().map(CodeSubmission::getScore).max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO));
            }
            attempt.setTotalScore(totalBest);
            attempt.setMaxScore(totalMax);
        }
        codeExamAttemptRepository.save(attempt);

        try {
            Map<String, Object> wsEvent = new LinkedHashMap<>();
            wsEvent.put("studentId", student.getId());
            wsEvent.put("studentName", student.getFullName());
            wsEvent.put("violationType", req.getViolationType());
            wsEvent.put("details", req.getDetails());
            wsEvent.put("currentViolationsCount", newCount);
            wsEvent.put("maxViolations", exam.getMaxViolations());
            wsEvent.put("autoSubmitted", locked);
            wsEvent.put("occurredAt", Instant.now().toString());
            messagingTemplate.convertAndSend("/topic/code-exam." + examId + ".violations", wsEvent);
        } catch (Exception ignored) {}

        return new CodeJudgeDto.CodeViolationResponse(newCount, exam.getMaxViolations(), locked, req.getDetails());
    }

    @Transactional(readOnly = true)
    public CodeJudgeDto.CodeExamStatisticsResponse getCodeExamStatistics(User teacher, Long examId) {
        CodeExam exam = codeExamRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = exam.getClassRoom();
        boolean isOwner = classRoom.getTeacher().getId().equals(teacher.getId())
                || exam.getTeacher().getId().equals(teacher.getId())
                || teacher.getRole() == Role.ADMIN;
        if (!isOwner) {
            throw new ForbiddenException("Chỉ giáo viên phụ trách lớp mới có quyền xem thống kê bài thi code");
        }

        List<CodeProblem> problems = problemRepository.findByCodeExamOrderByProblemOrderAsc(exam);
        Map<Long, BigDecimal> problemMaxMap = new LinkedHashMap<>();
        BigDecimal examMaxScore = BigDecimal.ZERO;
        for (CodeProblem p : problems) {
            BigDecimal pMax = testCaseRepository.findByProblemOrderByTestOrderAsc(p)
                    .stream().map(CodeTestCase::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
            problemMaxMap.put(p.getId(), pMax);
            examMaxScore = examMaxScore.add(pMax);
        }

        // Load all attempts and all submissions per problem
        List<CodeExamAttempt> attempts = codeExamAttemptRepository.findByCodeExamOrderByTotalScoreDesc(exam);
        Map<Long, CodeExamAttempt> attemptByStudentId = new LinkedHashMap<>();
        Map<Long, User> participantUsers = new LinkedHashMap<>();
        for (CodeExamAttempt a : attempts) {
            attemptByStudentId.put(a.getStudent().getId(), a);
            participantUsers.put(a.getStudent().getId(), a.getStudent());
        }

        // Map: problemId -> (studentId -> bestScore)
        Map<Long, Map<Long, BigDecimal>> problemStudentBest = new LinkedHashMap<>();
        for (CodeProblem p : problems) {
            Map<Long, BigDecimal> bestByStudent = new HashMap<>();
            List<CodeSubmission> subs = submissionRepository.findByProblemOrderBySubmittedAtDesc(p);
            for (CodeSubmission sub : subs) {
                User stu = sub.getStudent();
                if (stu.getId().equals(classRoom.getTeacher().getId()) || stu.getRole() == Role.TEACHER || stu.getRole() == Role.ADMIN) {
                    continue;
                }
                participantUsers.putIfAbsent(stu.getId(), stu);
                BigDecimal sc = sub.getScore() != null ? sub.getScore() : BigDecimal.ZERO;
                bestByStudent.merge(stu.getId(), sc, BigDecimal::max);
            }
            problemStudentBest.put(p.getId(), bestByStudent);
        }

        List<CodeJudgeDto.CodeStudentStatDetail> studentDetails = new ArrayList<>();
        List<Double> submittedScores = new ArrayList<>();

        for (User stu : participantUsers.values()) {
            CodeExamAttempt att = attemptByStudentId.get(stu.getId());
            List<BigDecimal> pScores = new ArrayList<>();
            BigDecimal computedTotal = BigDecimal.ZERO;
            int solvedCount = 0;

            for (CodeProblem p : problems) {
                BigDecimal pMax = problemMaxMap.getOrDefault(p.getId(), BigDecimal.ZERO);
                BigDecimal best = problemStudentBest.getOrDefault(p.getId(), Map.of()).getOrDefault(stu.getId(), BigDecimal.ZERO);
                pScores.add(best);
                computedTotal = computedTotal.add(best);
                if (pMax.compareTo(BigDecimal.ZERO) > 0 && best.compareTo(pMax) >= 0) {
                    solvedCount++;
                }
            }

            String status = att != null ? att.getStatus() : "IN_PROGRESS";
            BigDecimal finalScore = (att != null && !"IN_PROGRESS".equalsIgnoreCase(status))
                    ? att.getTotalScore()
                    : computedTotal;

            CodeJudgeDto.CodeStudentStatDetail sd = new CodeJudgeDto.CodeStudentStatDetail();
            sd.setStudentId(stu.getId());
            sd.setStudentName(stu.getFullName());
            sd.setStudentEmail(stu.getEmail());
            sd.setTotalScore(finalScore);
            sd.setMaxScore(examMaxScore);
            sd.setSolvedProblemsCount(solvedCount);
            sd.setTotalProblemsCount(problems.size());
            sd.setViolationsCount(att != null ? att.getViolationsCount() : 0);
            sd.setStatus(status);
            sd.setSubmittedAt(att != null ? att.getSubmittedAt() : null);
            sd.setProblemScores(pScores);
            studentDetails.add(sd);

            if (!"IN_PROGRESS".equalsIgnoreCase(status)) {
                submittedScores.add(finalScore != null ? finalScore.doubleValue() : 0.0);
            }
        }

        studentDetails.sort(Comparator.comparing(
                (CodeJudgeDto.CodeStudentStatDetail s) -> s.getTotalScore() != null ? s.getTotalScore() : BigDecimal.ZERO
        ).reversed());

        double avgScore = submittedScores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double maxSc = submittedScores.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double minSc = submittedScores.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double examMaxDouble = examMaxScore.doubleValue();
        double passThreshold = examMaxDouble > 0 ? examMaxDouble * 0.5 : 5.0;
        long passCount = submittedScores.stream().filter(s -> s >= passThreshold).count();
        double passRate = submittedScores.isEmpty() ? 0.0 : (passCount * 100.0 / submittedScores.size());

        // Score distribution normalized to scale 10
        Map<String, Integer> scoreDist = new LinkedHashMap<>();
        scoreDist.put("0-2", 0);
        scoreDist.put("2-4", 0);
        scoreDist.put("4-6", 0);
        scoreDist.put("6-8", 0);
        scoreDist.put("8-10", 0);

        for (double raw : submittedScores) {
            double norm = examMaxDouble > 0 ? (raw / examMaxDouble) * 10.0 : raw;
            if (norm < 2.0) scoreDist.put("0-2", scoreDist.get("0-2") + 1);
            else if (norm < 4.0) scoreDist.put("2-4", scoreDist.get("2-4") + 1);
            else if (norm < 6.0) scoreDist.put("4-6", scoreDist.get("4-6") + 1);
            else if (norm < 8.0) scoreDist.put("6-8", scoreDist.get("6-8") + 1);
            else scoreDist.put("8-10", scoreDist.get("8-10") + 1);
        }

        // Per-problem AC stats
        List<CodeJudgeDto.ProblemStatItem> problemStats = new ArrayList<>();
        int idx = 1;
        for (CodeProblem p : problems) {
            BigDecimal pMax = problemMaxMap.getOrDefault(p.getId(), BigDecimal.ZERO);
            Map<Long, BigDecimal> bestByStudent = problemStudentBest.getOrDefault(p.getId(), Map.of());
            int attempted = bestByStudent.size();
            int accepted = 0;
            for (BigDecimal b : bestByStudent.values()) {
                if (pMax.compareTo(BigDecimal.ZERO) > 0 && b.compareTo(pMax) >= 0) {
                    accepted++;
                }
            }
            int denom = Math.max(participantUsers.size(), attempted);
            double acPct = denom == 0 ? 0.0 : Math.round(accepted * 1000.0 / denom) / 10.0;

            CodeJudgeDto.ProblemStatItem item = new CodeJudgeDto.ProblemStatItem();
            item.setProblemId(p.getId());
            item.setQuestionOrder(idx++);
            item.setTitle(p.getTitle());
            item.setMaxScore(pMax);
            item.setAttemptedStudents(attempted);
            item.setAcceptedStudents(accepted);
            item.setCorrectPercentage(acPct);
            problemStats.add(item);
        }

        CodeJudgeDto.CodeExamStatisticsResponse res = new CodeJudgeDto.CodeExamStatisticsResponse();
        res.setExamId(exam.getId());
        res.setClassId(classRoom.getId());
        res.setTitle(exam.getTitle());
        res.setMaxScore(examMaxScore);
        res.setTotalAttempts(studentDetails.size());
        res.setSubmittedCount(submittedScores.size());
        res.setAverageScore(Math.round(avgScore * 100.0) / 100.0);
        res.setHighestScore(Math.round(maxSc * 100.0) / 100.0);
        res.setLowestScore(Math.round(minSc * 100.0) / 100.0);
        res.setPassRate(Math.round(passRate * 10.0) / 10.0);
        res.setScoreDistribution(scoreDist);
        res.setProblemStats(problemStats);
        res.setStudentAttempts(studentDetails);
        return res;
    }

    @Transactional(readOnly = true)
    public String exportCodeExamResultsCsv(User teacher, Long examId) {
        CodeJudgeDto.CodeExamStatisticsResponse stats = getCodeExamStatistics(teacher, examId);
        StringBuilder sb = new StringBuilder();
        sb.append("\uFEFF"); // UTF-8 BOM for Excel
        sb.append("STT,Ho va Ten,Email,Trang Thai,Tong Diem,Diem Toi Da,So Bai AC,Tong So Bai,So Lan Vi Pham,Thoi Gian Nop");
        for (CodeJudgeDto.ProblemStatItem p : stats.getProblemStats()) {
            sb.append(",\"").append(csvEscape("Bai " + p.getQuestionOrder() + ": " + p.getTitle())).append("\"");
        }
        sb.append("\n");

        int stt = 1;
        for (CodeJudgeDto.CodeStudentStatDetail s : stats.getStudentAttempts()) {
            sb.append(stt++).append(",")
                    .append("\"").append(csvEscape(s.getStudentName())).append("\",")
                    .append("\"").append(csvEscape(s.getStudentEmail())).append("\",")
                    .append("\"").append(csvEscape(s.getStatus())).append("\",")
                    .append(s.getTotalScore() != null ? s.getTotalScore() : 0).append(",")
                    .append(s.getMaxScore() != null ? s.getMaxScore() : 0).append(",")
                    .append(s.getSolvedProblemsCount()).append(",")
                    .append(s.getTotalProblemsCount()).append(",")
                    .append(s.getViolationsCount()).append(",")
                    .append("\"").append(s.getSubmittedAt() != null ? s.getSubmittedAt().toString() : "").append("\"");
            if (s.getProblemScores() != null) {
                for (BigDecimal ps : s.getProblemScores()) {
                    sb.append(",").append(ps != null ? ps : 0);
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        return value.replace("\"", "\"\"");
    }

    private CodeJudgeDto.CodeExamResponse mapCodeExam(CodeExam exam, User user, boolean isTeacher, boolean includeDetails) {
        CodeJudgeDto.CodeExamResponse res = new CodeJudgeDto.CodeExamResponse();
        res.setId(exam.getId());
        res.setClassId(exam.getClassRoom().getId());
        res.setTitle(exam.getTitle());
        res.setDescription(exam.getDescription());
        res.setAllowedLanguages(exam.getAllowedLanguages());
        res.setEnableProctoring(exam.isEnableProctoring());
        res.setMaxViolations(exam.getMaxViolations());
        res.setStartTime(exam.getStartTime());
        res.setEndTime(exam.getEndTime());
        res.setCreatedAt(exam.getCreatedAt());

        List<CodeProblem> problems = problemRepository.findByCodeExamOrderByProblemOrderAsc(exam);
        res.setProblemCount(problems.size());

        BigDecimal totalMax = BigDecimal.ZERO;
        BigDecimal myTotalBest = BigDecimal.ZERO;
        List<CodeJudgeDto.ProblemResponse> problemDtos = new ArrayList<>();
        for (CodeProblem p : problems) {
            CodeJudgeDto.ProblemResponse pr = mapProblem(p, user, isTeacher, includeDetails);
            totalMax = totalMax.add(pr.getMaxScore() != null ? pr.getMaxScore() : BigDecimal.ZERO);
            if (!isTeacher && pr.getMyBestScore() != null) {
                myTotalBest = myTotalBest.add(pr.getMyBestScore());
            }
            if (includeDetails) problemDtos.add(pr);
        }
        res.setMaxScore(totalMax);

        List<CodeExamAttempt> attempts = codeExamAttemptRepository.findByCodeExamOrderByTotalScoreDesc(exam);
        res.setSubmittedStudentsCount((int) attempts.stream().filter(a -> !"IN_PROGRESS".equals(a.getStatus())).count());

        if (!isTeacher && user != null) {
            Optional<CodeExamAttempt> myAtt = codeExamAttemptRepository.findByCodeExamAndStudent(exam, user);
            if (myAtt.isPresent()) {
                res.setMyAttemptStatus(myAtt.get().getStatus());
                res.setMyViolationsCount(myAtt.get().getViolationsCount());
                res.setMyTotalScore("IN_PROGRESS".equals(myAtt.get().getStatus()) ? myTotalBest : myAtt.get().getTotalScore());
            } else {
                res.setMyAttemptStatus("IN_PROGRESS");
                res.setMyViolationsCount(0);
                res.setMyTotalScore(myTotalBest);
            }
        }

        if (includeDetails) {
            res.setProblems(problemDtos);
            if (isTeacher) {
                res.setStudentAttempts(attempts.stream().map(this::mapAttemptDto).toList());
            }
        }
        return res;
    }

    private CodeJudgeDto.CodeExamAttemptDto mapAttemptDto(CodeExamAttempt a) {
        CodeJudgeDto.CodeExamAttemptDto dto = new CodeJudgeDto.CodeExamAttemptDto();
        dto.setStudentId(a.getStudent().getId());
        dto.setStudentName(a.getStudent().getFullName());
        dto.setStudentEmail(a.getStudent().getEmail());
        dto.setStatus(a.getStatus());
        dto.setTotalScore(a.getTotalScore());
        dto.setMaxScore(a.getMaxScore());
        dto.setViolationsCount(a.getViolationsCount());
        dto.setSubmittedAt(a.getSubmittedAt());
        return dto;
    }

    @Transactional
    public CodeJudgeDto.ProblemResponse createProblem(User teacher, CodeJudgeDto.CreateProblemRequest req) {
        ClassRoom classRoom = classRoomRepository.findById(req.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        if (!classRoom.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chỉ giáo viên phụ trách lớp mới có quyền tạo bài thi code");
        }
        if (req.getTestCases() == null || req.getTestCases().isEmpty()) {
            throw new BadRequestException("Bài thi code phải có ít nhất 1 test case");
        }

        CodeProblem problem = new CodeProblem();
        problem.setClassRoom(classRoom);
        problem.setTeacher(teacher);
        problem.setTitle(req.getTitle().trim());
        problem.setDescription(req.getDescription().trim());
        problem.setAllowedLanguages(req.getAllowedLanguages() != null && !req.getAllowedLanguages().isBlank()
                ? req.getAllowedLanguages().toUpperCase().trim()
                : "JAVA,PYTHON");
        problem.setTimeLimitMs(Math.max(500, Math.min(req.getTimeLimitMs(), 10000)));
        problem.setMemoryLimitMb(Math.max(32, Math.min(req.getMemoryLimitMb(), 512)));
        problem.setEnableProctoring(req.isEnableProctoring());
        problem.setMaxViolations(req.getMaxViolations() > 0 ? Math.min(req.getMaxViolations(), 20) : 3);
        problem.setStarterCode(req.getStarterCode());
        problem.setStartTime(req.getStartTime() != null ? req.getStartTime() : Instant.now());
        problem.setEndTime(req.getEndTime() != null ? req.getEndTime() : Instant.now().plus(7, ChronoUnit.DAYS));

        CodeProblem saved = problemRepository.save(problem);

        int order = 1;
        for (CodeJudgeDto.TestCaseRequest tcReq : req.getTestCases()) {
            CodeTestCase tc = new CodeTestCase();
            tc.setProblem(saved);
            tc.setTestOrder(order++);
            tc.setInputData(tcReq.getInputData() != null ? tcReq.getInputData() : "");
            tc.setExpectedOutput(tcReq.getExpectedOutput() != null ? tcReq.getExpectedOutput() : "");
            tc.setScore(tcReq.getScore() != null && tcReq.getScore().compareTo(BigDecimal.ZERO) > 0
                    ? tcReq.getScore()
                    : BigDecimal.valueOf(1.00));
            tc.setHidden(tcReq.isHidden());
            testCaseRepository.save(tc);
        }

        try {
            List<ClassMember> members = classMemberRepository.findByClassRoom(classRoom);
            for (ClassMember m : members) {
                notificationService.sendNotification(
                        m.getStudent(),
                        "Bài thi code mới: " + saved.getTitle(),
                        "Lớp " + classRoom.getName() + " có bài thi lập trình mới: " + saved.getTitle(),
                        "/pages/code-exam.html?problemId=" + saved.getId()
                );
            }
        } catch (Exception ignored) {}

        return mapProblem(saved, teacher, true, true);
    }

    @Transactional(readOnly = true)
    public List<CodeJudgeDto.ProblemResponse> listProblemsByClass(User user, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, user)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        return problemRepository.findByClassRoomOrderByCreatedAtDesc(classRoom)
                .stream()
                .map(p -> mapProblem(p, user, isTeacher, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public CodeJudgeDto.ProblemResponse getProblemDetail(User user, Long problemId) {
        CodeProblem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = problem.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, user)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        return mapProblem(problem, user, isTeacher, true);
    }

    @Transactional(readOnly = true)
    public List<CodeJudgeDto.SubmissionResponse> listSubmissions(User user, Long problemId) {
        CodeProblem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = problem.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, user)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        List<CodeSubmission> list = isTeacher
                ? submissionRepository.findByProblemOrderBySubmittedAtDesc(problem)
                : submissionRepository.findByProblemAndStudentOrderBySubmittedAtDesc(problem, user);
        return list.stream().map(this::mapSubmission).toList();
    }

    @Transactional
    public CodeJudgeDto.CodeViolationResponse recordViolation(User student, Long problemId, CodeJudgeDto.CodeViolationRequest req) {
        CodeProblem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = problem.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(student.getId()) || student.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }

        CodeViolation violation = new CodeViolation(problem, student, req.getViolationType(), req.getDetails());
        violationRepository.save(violation);

        int count = (int) violationRepository.countByProblemAndStudent(problem, student);
        boolean locked = problem.isEnableProctoring() && count >= problem.getMaxViolations();

        return new CodeJudgeDto.CodeViolationResponse(count, problem.getMaxViolations(), locked, req.getDetails());
    }

    @Transactional(readOnly = true)
    public SseEmitter submitAndStream(User student, Long problemId, CodeJudgeDto.SubmitCodeRequest req) {
        CodeProblem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài thi code"));
        ClassRoom classRoom = problem.getClassRoom();
        boolean isTeacher = classRoom.getTeacher().getId().equals(student.getId()) || student.getRole() == Role.ADMIN;
        if (!isTeacher && !classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        if (!isTeacher && Instant.now().isAfter(problem.getEndTime())) {
            throw new BadRequestException("Bài thi code đã hết hạn nộp bài");
        }
        if (!isTeacher && problem.getCodeExam() != null) {
            Optional<CodeExamAttempt> att = codeExamAttemptRepository.findByCodeExamAndStudent(problem.getCodeExam(), student);
            if (att.isPresent() && !"IN_PROGRESS".equals(att.get().getStatus())) {
                throw new ForbiddenException("Bạn đã nộp bài thi code này hoặc bài thi đã bị khóa.");
            }
        }
        if (!isTeacher && problem.isEnableProctoring()) {
            long violations = violationRepository.countByProblemAndStudent(problem, student);
            if (violations >= problem.getMaxViolations()) {
                throw new ForbiddenException("Bạn đã vượt quá số lần vi phạm tối đa và bị khóa quyền nộp bài.");
            }
        }

        String lang = req.getLanguage().trim().toUpperCase();
        List<String> allowed = Arrays.stream(problem.getAllowedLanguages().split(","))
                .map(String::trim).map(String::toUpperCase).toList();
        if (!allowed.contains(lang)) {
            throw new BadRequestException("Ngôn ngữ " + lang + " không được phép cho bài thi này");
        }

        // Snapshot du lieu sang DTO/record thuan truoc khi chay luong nen de tranh LazyInitializationException
        List<TestCaseSnapshot> testCaseSnapshots = testCaseRepository.findByProblemOrderByTestOrderAsc(problem)
                .stream()
                .map(tc -> new TestCaseSnapshot(tc.getInputData(), tc.getExpectedOutput(), tc.getScore(), tc.isHidden()))
                .toList();

        JudgeJob job = new JudgeJob(
                problem.getId(),
                problem.getTimeLimitMs(),
                problem.getMemoryLimitMb(),
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                lang,
                req.getSourceCode(),
                testCaseSnapshots
        );

        SseEmitter emitter = new SseEmitter(120_000L);
        JUDGE_EXECUTOR.submit(() -> executeAndStream(emitter, job));
        return emitter;
    }

    private void executeAndStream(SseEmitter emitter, JudgeJob job) {
        Path workDir = null;
        try {
            sendEvent(emitter, "status", Map.of("message", "Đang khởi tạo sandbox thực thi (" + job.lang() + ")..."));
            workDir = Files.createTempDirectory("edunetwork-judge-");

            String compileOutput = "";
            boolean compiledOk = true;
            List<String> runCommand;

            if ("JAVA".equals(job.lang())) {
                Path srcFile = workDir.resolve("Main.java");
                Files.writeString(srcFile, job.sourceCode(), StandardCharsets.UTF_8);
                String javacCmd = resolveJavaTool("javac");
                String javaCmd = resolveJavaTool("java");
                sendEvent(emitter, "status", Map.of("message", "Đang biên dịch Main.java..."));
                ExecResult comp = runProcess(List.of(javacCmd, "-J-Xmx96m", "-encoding", "UTF-8", srcFile.toString()), workDir, "", 15000);
                compileOutput = (comp.stdout + "\n" + comp.stderr).trim();
                compiledOk = !comp.timedOut && comp.exitCode == 0;
                int childMem = Math.min(job.memoryLimitMb(), 96);
                runCommand = List.of(javaCmd, "-Xmx" + childMem + "m", "-XX:+UseSerialGC", "-cp", workDir.toString(), "Main");
            } else if ("PYTHON".equals(job.lang())) {
                Path srcFile = workDir.resolve("main.py");
                Files.writeString(srcFile, job.sourceCode(), StandardCharsets.UTF_8);
                String pythonCmd = resolvePythonCommand(workDir);
                sendEvent(emitter, "status", Map.of("message", "Đang kiểm tra cú pháp Python..."));
                ExecResult comp = runProcess(List.of(pythonCmd, "-m", "py_compile", srcFile.toString()), workDir, "", 10000);
                compileOutput = (comp.stdout + "\n" + comp.stderr).trim();
                compiledOk = !comp.timedOut && comp.exitCode == 0;
                runCommand = List.of(pythonCmd, srcFile.toString());
            } else if ("CPP".equals(job.lang())) {
                Path srcFile = workDir.resolve("main.cpp");
                Path outExe = workDir.resolve(isWindows() ? "main.exe" : "main");
                Files.writeString(srcFile, job.sourceCode(), StandardCharsets.UTF_8);
                sendEvent(emitter, "status", Map.of("message", "Đang biên dịch main.cpp bằng g++..."));
                ExecResult comp = runProcess(List.of("g++", "-O2", srcFile.toString(), "-o", outExe.toString()), workDir, "", 15000);
                compileOutput = (comp.stdout + "\n" + comp.stderr).trim();
                compiledOk = !comp.timedOut && comp.exitCode == 0;
                runCommand = List.of(outExe.toString());
            } else {
                sendEvent(emitter, "compile", Map.of("success", false, "output", "Ngôn ngữ không được hỗ trợ: " + job.lang()));
                emitter.complete();
                return;
            }

            sendEvent(emitter, "compile", Map.of(
                    "success", compiledOk,
                    "output", compiledOk
                            ? (compileOutput.isEmpty() ? "Biên dịch thành công!" : compileOutput)
                            : (compileOutput.isEmpty() ? "Lỗi biên dịch (không có chi tiết)" : compileOutput)
            ));

            List<TestCaseSnapshot> testCases = job.testCases();
            BigDecimal maxScore = testCases.stream()
                    .map(TestCaseSnapshot::score)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (!compiledOk) {
                CodeJudgeDto.SubmissionResponse savedDto = saveSubmissionFromJob(job, "COMPILE_ERROR",
                        0, testCases.size(), BigDecimal.ZERO, maxScore, 0L, compileOutput);
                sendEvent(emitter, "done", savedDto);
                emitter.complete();
                return;
            }

            int passedCount = 0;
            BigDecimal totalScore = BigDecimal.ZERO;
            long totalTimeMs = 0;
            String overallStatus = "ACCEPTED";

            for (int i = 0; i < testCases.size(); i++) {
                TestCaseSnapshot tc = testCases.get(i);
                sendEvent(emitter, "status", Map.of("message", "Đang chạy Test case " + (i + 1) + "/" + testCases.size() + "..."));

                ExecResult run = runProcess(runCommand, workDir, tc.inputData(), job.timeLimitMs());
                totalTimeMs += run.durationMs;

                String tcStatus;
                BigDecimal earned = BigDecimal.ZERO;
                String actualOut = normalizeOutput(run.stdout);
                String expectedOut = normalizeOutput(tc.expectedOutput());

                if (run.timedOut) {
                    tcStatus = "TIME_LIMIT_EXCEEDED";
                    if ("ACCEPTED".equals(overallStatus)) overallStatus = "TIME_LIMIT_EXCEEDED";
                } else if (run.exitCode != 0) {
                    tcStatus = "RUNTIME_ERROR";
                    if ("ACCEPTED".equals(overallStatus)) overallStatus = "RUNTIME_ERROR";
                } else if (actualOut.equals(expectedOut)) {
                    tcStatus = "PASSED";
                    passedCount++;
                    earned = tc.score();
                    totalScore = totalScore.add(earned);
                } else {
                    tcStatus = "WRONG_ANSWER";
                    if ("ACCEPTED".equals(overallStatus)) overallStatus = "WRONG_ANSWER";
                }

                Map<String, Object> tcEvent = new LinkedHashMap<>();
                tcEvent.put("index", i + 1);
                tcEvent.put("total", testCases.size());
                tcEvent.put("hidden", tc.hidden());
                tcEvent.put("status", tcStatus);
                tcEvent.put("timeMs", run.durationMs);
                tcEvent.put("scoreEarned", earned);
                tcEvent.put("maxScore", tc.score());
                if (!tc.hidden()) {
                    tcEvent.put("input", tc.inputData());
                    tcEvent.put("expected", expectedOut);
                    tcEvent.put("actual", actualOut);
                }
                if (run.stderr != null && !run.stderr.isBlank()) {
                    tcEvent.put("error", run.stderr.trim());
                }

                sendEvent(emitter, "testcase", tcEvent);
            }

            if (passedCount == testCases.size()) {
                overallStatus = "ACCEPTED";
            } else if (passedCount > 0 && "WRONG_ANSWER".equals(overallStatus)) {
                overallStatus = "PARTIAL";
            }

            CodeJudgeDto.SubmissionResponse savedDto = saveSubmissionFromJob(job, overallStatus,
                    passedCount, testCases.size(), totalScore, maxScore, totalTimeMs, compileOutput);

            sendEvent(emitter, "done", savedDto);
            emitter.complete();
        } catch (Exception e) {
            log.error("Lỗi khi chấm code: {}", e.getMessage(), e);
            try {
                sendEvent(emitter, "error", Map.of("message", "Lỗi hệ thống chấm bài: " + e.getMessage()));
                emitter.complete();
            } catch (Exception ignored) {}
        } finally {
            deleteDirectoryQuietly(workDir);
        }
    }

    private CodeJudgeDto.SubmissionResponse saveSubmissionFromJob(
            JudgeJob job,
            String status,
            int passedTests,
            int totalTests,
            BigDecimal score,
            BigDecimal maxScore,
            long executionTimeMs,
            String compileOutput
    ) {
        CodeSubmission sub = new CodeSubmission();
        sub.setProblem(problemRepository.getReferenceById(job.problemId()));
        sub.setStudent(userRepository.getReferenceById(job.studentId()));
        sub.setLanguage(job.lang());
        sub.setSourceCode(job.sourceCode());
        sub.setStatus(status);
        sub.setPassedTests(passedTests);
        sub.setTotalTests(totalTests);
        sub.setScore(score);
        sub.setMaxScore(maxScore);
        sub.setExecutionTimeMs(executionTimeMs);
        sub.setCompileOutput(compileOutput);
        CodeSubmission saved = submissionRepository.save(sub);

        CodeJudgeDto.SubmissionResponse dto = new CodeJudgeDto.SubmissionResponse();
        dto.setId(saved.getId());
        dto.setProblemId(job.problemId());
        dto.setStudentId(job.studentId());
        dto.setStudentName(job.studentName());
        dto.setStudentEmail(job.studentEmail());
        dto.setLanguage(saved.getLanguage());
        dto.setSourceCode(saved.getSourceCode());
        dto.setStatus(saved.getStatus());
        dto.setPassedTests(saved.getPassedTests());
        dto.setTotalTests(saved.getTotalTests());
        dto.setScore(saved.getScore());
        dto.setMaxScore(saved.getMaxScore());
        dto.setExecutionTimeMs(saved.getExecutionTimeMs());
        dto.setCompileOutput(saved.getCompileOutput());
        dto.setSubmittedAt(saved.getSubmittedAt());
        return dto;
    }

    private ExecResult runProcess(List<String> command, Path workDir, String stdinData, long timeoutMs) {
        long start = System.currentTimeMillis();
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(workDir.toFile());
            Process process = pb.start();

            if (stdinData != null && !stdinData.isEmpty()) {
                try (OutputStream os = process.getOutputStream()) {
                    os.write(stdinData.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                } catch (IOException ignored) {}
            } else {
                try { process.getOutputStream().close(); } catch (IOException ignored) {}
            }

            Future<String> stdoutFuture = JUDGE_EXECUTOR.submit(() -> readStreamLimited(process.getInputStream()));
            Future<String> stderrFuture = JUDGE_EXECUTOR.submit(() -> readStreamLimited(process.getErrorStream()));

            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            long duration = System.currentTimeMillis() - start;

            if (!finished) {
                process.destroyForcibly();
                return new ExecResult(-1, "", "Vượt quá giới hạn thời gian (" + timeoutMs + "ms)", duration, true);
            }

            String out = stdoutFuture.get(2, TimeUnit.SECONDS);
            String err = stderrFuture.get(2, TimeUnit.SECONDS);
            return new ExecResult(process.exitValue(), out, err, duration, false);
        } catch (IOException e) {
            return new ExecResult(-1, "", "Không tìm thấy trình biên dịch/thực thi trên máy chủ: " + e.getMessage(), System.currentTimeMillis() - start, false);
        } catch (Exception e) {
            return new ExecResult(-1, "", e.getMessage(), System.currentTimeMillis() - start, false);
        }
    }

    private String readStreamLimited(InputStream is) {
        try (InputStream in = is) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int total = 0;
            int n;
            while ((n = in.read(buf)) != -1) {
                if (total + n > MAX_OUTPUT_BYTES) {
                    baos.write(buf, 0, Math.max(0, MAX_OUTPUT_BYTES - total));
                    break;
                }
                baos.write(buf, 0, n);
                total += n;
            }
            return baos.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private String normalizeOutput(String s) {
        if (s == null) return "";
        return s.replace("\r\n", "\n").trim();
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private String resolveJavaTool(String toolName) {
        String javaHome = System.getProperty("java.home");
        if (javaHome != null && !javaHome.isBlank()) {
            String exe = isWindows() ? toolName + ".exe" : toolName;
            Path direct = Paths.get(javaHome, "bin", exe);
            if (Files.isExecutable(direct)) {
                return direct.toString();
            }
            Path parent = Paths.get(javaHome).getParent();
            if (parent != null) {
                Path parentBin = parent.resolve("bin").resolve(exe);
                if (Files.isExecutable(parentBin)) {
                    return parentBin.toString();
                }
            }
        }
        return toolName;
    }

    private String resolvePythonCommand(Path workDir) {
        List<String> candidates = isWindows() ? List.of("python", "py", "python3") : List.of("python3", "python");
        for (String cmd : candidates) {
            ExecResult check = runProcess(List.of(cmd, "--version"), workDir, "", 3000);
            if (!check.timedOut && check.exitCode == 0) {
                return cmd;
            }
        }
        return isWindows() ? "python" : "python3";
    }

    private void sendEvent(SseEmitter emitter, String name, Object data) throws IOException {
        emitter.send(SseEmitter.event().name(name).data(data));
    }

    private void deleteDirectoryQuietly(Path dir) {
        if (dir == null) return;
        try {
            Files.walk(dir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                    });
        } catch (IOException ignored) {}
    }

    private CodeJudgeDto.ProblemResponse mapProblem(CodeProblem p, User user, boolean isTeacher, boolean includeTests) {
        CodeJudgeDto.ProblemResponse res = new CodeJudgeDto.ProblemResponse();
        res.setId(p.getId());
        res.setClassId(p.getClassRoom().getId());
        res.setTitle(p.getTitle());
        res.setDescription(p.getDescription());
        res.setAllowedLanguages(p.getAllowedLanguages());
        res.setTimeLimitMs(p.getTimeLimitMs());
        res.setMemoryLimitMb(p.getMemoryLimitMb());
        res.setEnableProctoring(p.isEnableProctoring());
        res.setMaxViolations(p.getMaxViolations());
        res.setStarterCode(p.getStarterCode());
        if (!isTeacher && user != null) {
            res.setMyViolationsCount((int) violationRepository.countByProblemAndStudent(p, user));
        }
        res.setStartTime(p.getStartTime());
        res.setEndTime(p.getEndTime());
        res.setCreatedAt(p.getCreatedAt());

        List<CodeTestCase> tcs = testCaseRepository.findByProblemOrderByTestOrderAsc(p);
        res.setTestCaseCount(tcs.size());
        res.setMaxScore(tcs.stream().map(CodeTestCase::getScore).reduce(BigDecimal.ZERO, BigDecimal::add));

        if (isTeacher) {
            res.setTotalSubmissions(submissionRepository.findByProblemOrderBySubmittedAtDesc(p).size());
        } else {
            List<CodeSubmission> mySubs = submissionRepository.findByProblemAndStudentOrderBySubmittedAtDesc(p, user);
            res.setTotalSubmissions(mySubs.size());
            mySubs.stream().map(CodeSubmission::getScore).max(Comparator.naturalOrder()).ifPresent(res::setMyBestScore);
        }

        if (includeTests) {
            res.setTestCases(tcs.stream().map(tc -> {
                CodeJudgeDto.TestCaseDto dto = new CodeJudgeDto.TestCaseDto();
                dto.setId(tc.getId());
                dto.setTestOrder(tc.getTestOrder());
                dto.setScore(tc.getScore());
                dto.setHidden(tc.isHidden());
                if (isTeacher || !tc.isHidden()) {
                    dto.setInputData(tc.getInputData());
                    dto.setExpectedOutput(tc.getExpectedOutput());
                }
                return dto;
            }).toList());
        }
        return res;
    }

    private CodeJudgeDto.SubmissionResponse mapSubmission(CodeSubmission s) {
        CodeJudgeDto.SubmissionResponse dto = new CodeJudgeDto.SubmissionResponse();
        dto.setId(s.getId());
        dto.setProblemId(s.getProblem().getId());
        dto.setStudentId(s.getStudent().getId());
        dto.setStudentName(s.getStudent().getFullName());
        dto.setStudentEmail(s.getStudent().getEmail());
        dto.setLanguage(s.getLanguage());
        dto.setSourceCode(s.getSourceCode());
        dto.setStatus(s.getStatus());
        dto.setPassedTests(s.getPassedTests());
        dto.setTotalTests(s.getTotalTests());
        dto.setScore(s.getScore());
        dto.setMaxScore(s.getMaxScore());
        dto.setExecutionTimeMs(s.getExecutionTimeMs());
        dto.setCompileOutput(s.getCompileOutput());
        dto.setSubmittedAt(s.getSubmittedAt());
        return dto;
    }

    private record ExecResult(int exitCode, String stdout, String stderr, long durationMs, boolean timedOut) {}
    private record TestCaseSnapshot(String inputData, String expectedOutput, BigDecimal score, boolean hidden) {}
    private record JudgeJob(
            Long problemId,
            int timeLimitMs,
            int memoryLimitMb,
            Long studentId,
            String studentName,
            String studentEmail,
            String lang,
            String sourceCode,
            List<TestCaseSnapshot> testCases
    ) {}
}
