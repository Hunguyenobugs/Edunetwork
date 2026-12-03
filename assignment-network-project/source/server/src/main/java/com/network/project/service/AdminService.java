package com.network.project.service;

import com.network.project.dto.AdminDto;
import com.network.project.entity.RefreshToken;
import com.network.project.entity.Role;
import com.network.project.entity.User;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final AssignmentRepository assignmentRepository;
    private final ExamRepository examRepository;
    private final ForumPostRepository forumPostRepository;
    private final StoredFileRepository storedFileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            UserRepository userRepository,
            AssignmentRepository assignmentRepository,
            ExamRepository examRepository,
            ForumPostRepository forumPostRepository,
            StoredFileRepository storedFileRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuthService authService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.examRepository = examRepository;
        this.forumPostRepository = forumPostRepository;
        this.storedFileRepository = storedFileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminDto.SystemStatsResponse getSystemStats() {
        List<User> allUsers = userRepository.findAll();
        AdminDto.SystemStatsResponse stats = new AdminDto.SystemStatsResponse();
        stats.setTotalUsers(allUsers.size());
        stats.setTeacherCount(allUsers.stream().filter(u -> u.getRole() == Role.TEACHER).count());
        stats.setStudentCount(allUsers.stream().filter(u -> u.getRole() == Role.STUDENT).count());
        stats.setAdminCount(allUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count());
        stats.setLockedUserCount(allUsers.stream().filter(u -> !"ACTIVE".equalsIgnoreCase(u.getStatus())).count());
        stats.setTotalAssignments(assignmentRepository.count());
        stats.setTotalExams(examRepository.count());
        stats.setTotalForumPosts(forumPostRepository.count());
        stats.setTotalFiles(storedFileRepository.count());
        return stats;
    }

    @Transactional(readOnly = true)
    public List<AdminDto.AdminUserItem> listUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::mapUser)
                .toList();
    }

    @Transactional
    public AdminDto.AdminUserItem createUser(AdminDto.CreateUserRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email này đã được đăng ký trên hệ thống");
        }
        User user = new User(
                email,
                passwordEncoder.encode(request.getPassword()),
                request.getFullName().trim(),
                request.getRole()
        );
        return mapUser(userRepository.save(user));
    }

    @Transactional
    public AdminDto.AdminUserItem updateUserRole(User admin, Long userId, Role newRole) {
        if (admin.getId().equals(userId) && newRole != Role.ADMIN) {
            throw new BadRequestException("Không thể tự hạ quyền quản trị viên của chính mình");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        target.setRole(newRole);
        return mapUser(userRepository.save(target));
    }

    @Transactional
    public AdminDto.AdminUserItem updateUserStatus(User admin, Long userId, String status) {
        if (admin.getId().equals(userId)) {
            throw new BadRequestException("Không thể tự khóa tài khoản của chính mình");
        }
        String normalized = status.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"LOCKED".equals(normalized)) {
            throw new BadRequestException("Trạng thái không hợp lệ (chỉ chấp nhận ACTIVE hoặc LOCKED)");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
        target.setStatus(normalized);
        User saved = userRepository.save(target);

        if ("LOCKED".equals(normalized)) {
            List<RefreshToken> activeTokens = refreshTokenRepository.findByUserIdAndRevokedFalse(saved.getId());
            for (RefreshToken token : activeTokens) {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            }
        }
        return mapUser(saved);
    }

    private AdminDto.AdminUserItem mapUser(User u) {
        AdminDto.AdminUserItem item = new AdminDto.AdminUserItem();
        item.setId(u.getId());
        item.setEmail(u.getEmail());
        item.setFullName(u.getFullName());
        item.setRole(u.getRole());
        item.setStatus(u.getStatus());
        item.setOnline(authService.isUserOnline(u.getId()));
        item.setCreatedAt(u.getCreatedAt());
        return item;
    }
}
