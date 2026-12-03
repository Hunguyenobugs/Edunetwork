package com.network.project.service;

import com.network.project.dto.AssignmentDto;
import com.network.project.entity.*;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ForbiddenException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final GradeHistoryRepository gradeHistoryRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final StoredFileRepository storedFileRepository;
    private final NotificationService notificationService;

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            AssignmentSubmissionRepository submissionRepository,
            GradeHistoryRepository gradeHistoryRepository,
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            StoredFileRepository storedFileRepository,
            NotificationService notificationService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.gradeHistoryRepository = gradeHistoryRepository;
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.storedFileRepository = storedFileRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public AssignmentDto.AssignmentResponse createAssignment(User teacher, AssignmentDto.CreateAssignmentRequest request) {
        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        if (!classRoom.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chi giao vien chu nhiem moi co quyen giao bai tap");
        }

        StoredFile attachment = null;
        if (request.getAttachmentFileId() != null) {
            attachment = storedFileRepository.findById(request.getAttachmentFileId())
                    .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay file de bai"));
        }

        Assignment assignment = new Assignment();
        assignment.setClassRoom(classRoom);
        assignment.setTeacher(teacher);
        assignment.setTitle(request.getTitle().trim());
        assignment.setDescription(request.getDescription());
        assignment.setAttachmentFile(attachment);
        assignment.setStartTime(request.getStartTime() != null ? request.getStartTime() : Instant.now());
        assignment.setEndTime(request.getEndTime() != null ? request.getEndTime() : Instant.now().plus(7, java.time.temporal.ChronoUnit.DAYS));
        assignment.setAllowLateSubmission(request.isAllowLateSubmission());

        Assignment saved = assignmentRepository.save(assignment);

        // Gui thong bao toi toan bo hoc sinh trong lop
        List<ClassMember> members = classMemberRepository.findByClassRoomOrderByJoinedAtAsc(classRoom);
        for (ClassMember m : members) {
            notificationService.sendNotification(
                    m.getStudent(),
                    "Bai tap moi: " + saved.getTitle(),
                    "Giao vien da giao bai tap moi cho lop " + classRoom.getName(),
                    "/pages/assignment-detail.html?id=" + saved.getId()
            );
        }

        return mapToAssignmentResponse(saved, null);
    }

    @Transactional(readOnly = true)
    public List<AssignmentDto.AssignmentResponse> getAssignmentsByClass(User user, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId()) || user.getRole() == Role.ADMIN;
        List<Assignment> assignments = assignmentRepository.findByClassRoomOrderByCreatedAtDesc(classRoom);

        return assignments.stream().map(a -> {
            AssignmentSubmission mySub = isTeacher ? null : submissionRepository.findByAssignmentAndStudent(a, user).orElse(null);
            return mapToAssignmentResponse(a, mySub);
        }).toList();
    }

    @Transactional(readOnly = true)
    public AssignmentDto.AssignmentResponse getAssignmentDetail(User user, Long assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay bai tap"));

        AssignmentSubmission mySub = submissionRepository.findByAssignmentAndStudent(assignment, user).orElse(null);
        return mapToAssignmentResponse(assignment, mySub);
    }

    @Transactional
    public AssignmentDto.SubmissionDto submitAssignment(User student, Long assignmentId, Long fileId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay bai tap"));

        ClassRoom classRoom = assignment.getClassRoom();
        if (!classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new ForbiddenException("Ban khong thuoc lop hoc nay de nop bai");
        }

        StoredFile file = storedFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay file bai lam"));

        Instant now = Instant.now();
        boolean isLate = now.isAfter(assignment.getEndTime());

        if (isLate && !assignment.isAllowLateSubmission()) {
            throw new BadRequestException("Bai tap da het han nop va khong cho phep nop tre");
        }

        Optional<AssignmentSubmission> existing = submissionRepository.findByAssignmentAndStudent(assignment, student);
        AssignmentSubmission submission;

        if (existing.isPresent()) {
            submission = existing.get();
            submission.setFile(file);
            submission.setSubmittedAt(now);
            submission.setLate(isLate);
        } else {
            submission = new AssignmentSubmission();
            submission.setAssignment(assignment);
            submission.setStudent(student);
            submission.setFile(file);
            submission.setSubmittedAt(now);
            submission.setLate(isLate);
        }

        AssignmentSubmission saved = submissionRepository.save(submission);

        // Thong bao thoi gian thuc cho giao vien phu trach lop khi co bai nop moi
        try {
            if (classRoom.getTeacher() != null && !classRoom.getTeacher().getId().equals(student.getId())) {
                notificationService.sendNotification(
                        classRoom.getTeacher(),
                        "Bài nộp mới: " + assignment.getTitle(),
                        student.getFullName() + " vừa nộp bài trong lớp " + classRoom.getName(),
                        "/pages/grading.html?assignmentId=" + assignment.getId()
                );
            }
        } catch (Exception ignored) {}

        return mapToSubmissionDto(saved);
    }

    @Transactional(readOnly = true)
    public List<AssignmentDto.SubmissionDto> getSubmissions(User teacher, Long assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay bai tap"));

        if (!assignment.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chi giao vien moi co quyen xem danh sach bai nop");
        }

        List<AssignmentSubmission> list = submissionRepository.findByAssignmentOrderBySubmittedAtAsc(assignment);
        return list.stream().map(this::mapToSubmissionDto).toList();
    }

    @Transactional
    public AssignmentDto.SubmissionDto gradeSubmission(User teacher, Long submissionId, AssignmentDto.GradeSubmissionRequest request) {
        AssignmentSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay bai nop"));

        Assignment assignment = submission.getAssignment();
        if (!assignment.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chi giao vien chu nhiem moi co quyen cham diem");
        }

        // Luu lich su sua diem
        GradeHistory history = new GradeHistory(
                submission,
                teacher,
                submission.getScore(),
                request.getScore(),
                request.getFeedback()
        );
        gradeHistoryRepository.save(history);

        submission.setScore(request.getScore());
        submission.setFeedback(request.getFeedback());
        submission.setGradedAt(Instant.now());
        submission.setGradedBy(teacher);
        AssignmentSubmission saved = submissionRepository.save(submission);

        // Gui thong bao toi hoc sinh
        notificationService.sendNotification(
                submission.getStudent(),
                "Diem bai tap: " + assignment.getTitle(),
                "Bai tap cua ban da duoc cham: " + request.getScore() + "/10.00",
                "/pages/assignment-detail.html?id=" + assignment.getId()
        );

        return mapToSubmissionDto(saved);
    }

    private AssignmentDto.AssignmentResponse mapToAssignmentResponse(Assignment a, AssignmentSubmission mySub) {
        AssignmentDto.AssignmentResponse r = new AssignmentDto.AssignmentResponse();
        r.setId(a.getId());
        r.setClassId(a.getClassRoom().getId());
        r.setTitle(a.getTitle());
        r.setDescription(a.getDescription());
        if (a.getAttachmentFile() != null) {
            r.setAttachmentFileId(a.getAttachmentFile().getId());
            r.setAttachmentFileUuid(a.getAttachmentFile().getFileUuid());
            r.setAttachmentFileName(a.getAttachmentFile().getOriginalName());
        }
        r.setStartTime(a.getStartTime());
        r.setEndTime(a.getEndTime());
        r.setAllowLateSubmission(a.isAllowLateSubmission());
        r.setCreatedAt(a.getCreatedAt());

        List<AssignmentSubmission> subs = submissionRepository.findByAssignmentOrderBySubmittedAtAsc(a);
        r.setTotalSubmissions(subs.size());
        int unGraded = (int) subs.stream().filter(s -> s.getScore() == null).count();
        r.setUnGradedSubmissions(unGraded);

        if (mySub != null) {
            r.setSubmittedByMe(true);
            r.setMyScore(mySub.getScore());
            r.setMySubmission(mapToSubmissionDto(mySub));
        } else {
            r.setSubmittedByMe(false);
        }

        return r;
    }

    private AssignmentDto.SubmissionDto mapToSubmissionDto(AssignmentSubmission s) {
        AssignmentDto.SubmissionDto dto = new AssignmentDto.SubmissionDto();
        dto.setId(s.getId());
        dto.setStudentId(s.getStudent().getId());
        dto.setStudentName(s.getStudent().getFullName());
        dto.setStudentEmail(s.getStudent().getEmail());
        dto.setFileId(s.getFile().getId());
        dto.setFileUuid(s.getFile().getFileUuid());
        dto.setFileName(s.getFile().getOriginalName());
        dto.setSubmittedAt(s.getSubmittedAt());
        dto.setLate(s.isLate());
        dto.setScore(s.getScore());
        dto.setFeedback(s.getFeedback());
        dto.setGradedAt(s.getGradedAt());
        dto.setGradedByName(s.getGradedBy() != null ? s.getGradedBy().getFullName() : null);

        List<GradeHistory> histories = gradeHistoryRepository.findBySubmissionOrderByChangedAtDesc(s);
        dto.setGradeHistories(histories.stream().map(h -> new AssignmentDto.GradeHistoryDto(
                h.getId(), h.getGradedBy().getFullName(), h.getOldScore(), h.getNewScore(), h.getFeedback(), h.getChangedAt()
        )).toList());

        return dto;
    }
}
