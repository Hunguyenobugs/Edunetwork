package com.network.project.service;

import com.network.project.dto.ClassDto;
import com.network.project.entity.ClassMember;
import com.network.project.entity.ClassRoom;
import com.network.project.entity.Role;
import com.network.project.entity.User;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ForbiddenException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.ClassMemberRepository;
import com.network.project.repository.ClassRoomRepository;
import com.network.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
@Service
public class ClassService {

    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final UserRepository userRepository;
    private final QrCodeService qrCodeService;
    private final AuthService authService;
    private final NotificationService notificationService;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    private static final String CHAR_POOL = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public ClassService(
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            UserRepository userRepository,
            QrCodeService qrCodeService,
            AuthService authService,
            NotificationService notificationService
    ) {
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.userRepository = userRepository;
        this.qrCodeService = qrCodeService;
        this.authService = authService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ClassDto.ClassResponse createClass(User teacher, ClassDto.CreateClassRequest request) {
        if (teacher.getRole() != Role.TEACHER && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chi giao vien moi co quyen tao lop hoc");
        }

        String code = generateUniqueClassCode();
        ClassRoom classRoom = new ClassRoom(code, request.getName().trim(), request.getDescription(), teacher);
        ClassRoom saved = classRoomRepository.save(classRoom);

        return mapToClassResponse(saved, 0);
    }

    @Transactional
    public ClassDto.ClassResponse updateClass(User teacher, Long classId, ClassDto.UpdateClassRequest request) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        verifyClassOwnership(classRoom, teacher);

        classRoom.setName(request.getName().trim());
        classRoom.setDescription(request.getDescription());
        ClassRoom saved = classRoomRepository.save(classRoom);

        int studentCount = classMemberRepository.findByClassRoomOrderByJoinedAtAsc(saved).size();
        return mapToClassResponse(saved, studentCount);
    }

    @Transactional
    public void toggleEnrollment(User teacher, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        verifyClassOwnership(classRoom, teacher);
        classRoom.setAllowEnrollment(!classRoom.isAllowEnrollment());
        classRoomRepository.save(classRoom);
    }

    @Transactional
    public void removeStudent(User teacher, Long classId, Long studentId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        verifyClassOwnership(classRoom, teacher);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay hoc sinh"));

        classMemberRepository.deleteByClassRoomAndStudent(classRoom, student);
    }

    @Transactional
    public ClassDto.ClassResponse joinClass(User student, String code) {
        ClassRoom classRoom = classRoomRepository.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Ma lop hoc khong dung hoac khong ton tai"));

        if (!classRoom.isAllowEnrollment()) {
            throw new BadRequestException("Lop hoc hien da dong nhan hoc sinh moi");
        }

        if (classRoom.getTeacher().getId().equals(student.getId())) {
            throw new BadRequestException("Ban la giao vien tao lop nay, khong can tham gia duoi tu cach hoc sinh");
        }

        if (classMemberRepository.existsByClassRoomAndStudent(classRoom, student)) {
            throw new BadRequestException("Ban da tham gia lop hoc nay roi");
        }

        ClassMember member = new ClassMember(classRoom, student);
        classMemberRepository.save(member);

        try {
            notificationService.sendNotification(
                    classRoom.getTeacher(),
                    "Học sinh mới tham gia lớp",
                    student.getFullName() + " vừa tham gia lớp " + classRoom.getName(),
                    "/pages/class-detail.html?id=" + classRoom.getId() + "&tab=members"
            );
        } catch (Exception ignored) {}

        int studentCount = classMemberRepository.findByClassRoomOrderByJoinedAtAsc(classRoom).size();
        return mapToClassResponse(classRoom, studentCount);
    }

    @Transactional(readOnly = true)
    public List<ClassDto.ClassResponse> getMyClasses(User user) {
        if (user.getRole() == Role.TEACHER) {
            List<ClassRoom> classes = classRoomRepository.findByTeacherOrderByCreatedAtDesc(user);
            return classes.stream().map(c -> {
                int count = classMemberRepository.findByClassRoomOrderByJoinedAtAsc(c).size();
                return mapToClassResponse(c, count);
            }).toList();
        } else {
            List<ClassMember> memberships = classMemberRepository.findByStudentOrderByJoinedAtDesc(user);
            return memberships.stream().map(m -> {
                ClassRoom c = m.getClassRoom();
                int count = classMemberRepository.findByClassRoomOrderByJoinedAtAsc(c).size();
                return mapToClassResponse(c, count);
            }).toList();
        }
    }

    @Transactional(readOnly = true)
    public ClassDto.ClassDetailResponse getClassDetail(User user, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        // Kiem tra quyen truy cap lop (giao vien so huu hoac hoc sinh da tham gia lop)
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId());
        boolean isStudentMember = classMemberRepository.existsByClassRoomAndStudent(classRoom, user);

        if (!isTeacher && !isStudentMember && user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Ban khong co quyen truy cap vao lop hoc nay");
        }

        List<ClassMember> members = classMemberRepository.findByClassRoomOrderByJoinedAtAsc(classRoom);

        List<ClassDto.MemberDto> teachers = List.of(new ClassDto.MemberDto(
                classRoom.getTeacher().getId(),
                classRoom.getTeacher().getEmail(),
                classRoom.getTeacher().getFullName(),
                classRoom.getCreatedAt(),
                authService.isUserOnline(classRoom.getTeacher().getId())
        ));

        List<ClassDto.MemberDto> students = members.stream().map(m -> new ClassDto.MemberDto(
                m.getStudent().getId(),
                m.getStudent().getEmail(),
                m.getStudent().getFullName(),
                m.getJoinedAt(),
                authService.isUserOnline(m.getStudent().getId())
        )).toList();

        String cleanFrontendUrl = frontendUrl.replaceAll("/$", "");
        String joinUrl = cleanFrontendUrl + "/pages/join.html?code=" + classRoom.getCode();
        String qrCodeBase64 = qrCodeService.generateQrCodeBase64(joinUrl, 250, 250);

        ClassDto.ClassResponse classInfo = mapToClassResponse(classRoom, students.size());

        ClassDto.ClassDetailResponse response = new ClassDto.ClassDetailResponse();
        response.setClassInfo(classInfo);
        response.setTeachers(teachers);
        response.setStudents(students);
        response.setJoinUrl(joinUrl);
        response.setQrCodeBase64(qrCodeBase64);

        return response;
    }

    private void verifyClassOwnership(ClassRoom classRoom, User teacher) {
        if (!classRoom.getTeacher().getId().equals(teacher.getId()) && teacher.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Ban khong phai giao vien chu nhiem cua lop hoc nay");
        }
    }

    private String generateUniqueClassCode() {
        for (int i = 0; i < 100; i++) {
            StringBuilder sb = new StringBuilder(6);
            for (int j = 0; j < 6; j++) {
                sb.append(CHAR_POOL.charAt(RANDOM.nextInt(CHAR_POOL.length())));
            }
            String code = sb.toString();
            if (!classRoomRepository.existsByCode(code)) {
                return code;
            }
        }
        return UUID.randomUUID().toString().substring(0, 7).toUpperCase();
    }

    private ClassDto.ClassResponse mapToClassResponse(ClassRoom c, int studentCount) {
        ClassDto.ClassResponse r = new ClassDto.ClassResponse();
        r.setId(c.getId());
        r.setCode(c.getCode());
        r.setName(c.getName());
        r.setDescription(c.getDescription());
        r.setTeacherId(c.getTeacher().getId());
        r.setTeacherName(c.getTeacher().getFullName());
        r.setTeacherEmail(c.getTeacher().getEmail());
        r.setAllowEnrollment(c.isAllowEnrollment());
        r.setStudentCount(studentCount);
        r.setCreatedAt(c.getCreatedAt());
        return r;
    }
}
