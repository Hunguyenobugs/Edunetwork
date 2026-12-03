package com.network.project.dto;

import com.network.project.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class AdminDto {

    public static class SystemStatsResponse {
        private long totalUsers;
        private long teacherCount;
        private long studentCount;
        private long adminCount;
        private long lockedUserCount;
        private long totalAssignments;
        private long totalExams;
        private long totalForumPosts;
        private long totalFiles;

        public long getTotalUsers() { return totalUsers; }
        public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
        public long getTeacherCount() { return teacherCount; }
        public void setTeacherCount(long teacherCount) { this.teacherCount = teacherCount; }
        public long getStudentCount() { return studentCount; }
        public void setStudentCount(long studentCount) { this.studentCount = studentCount; }
        public long getAdminCount() { return adminCount; }
        public void setAdminCount(long adminCount) { this.adminCount = adminCount; }
        public long getLockedUserCount() { return lockedUserCount; }
        public void setLockedUserCount(long lockedUserCount) { this.lockedUserCount = lockedUserCount; }
        public long getTotalAssignments() { return totalAssignments; }
        public void setTotalAssignments(long totalAssignments) { this.totalAssignments = totalAssignments; }
        public long getTotalExams() { return totalExams; }
        public void setTotalExams(long totalExams) { this.totalExams = totalExams; }
        public long getTotalForumPosts() { return totalForumPosts; }
        public void setTotalForumPosts(long totalForumPosts) { this.totalForumPosts = totalForumPosts; }
        public long getTotalFiles() { return totalFiles; }
        public void setTotalFiles(long totalFiles) { this.totalFiles = totalFiles; }
    }

    public static class AdminUserItem {
        private Long id;
        private String email;
        private String fullName;
        private Role role;
        private String status;
        private boolean online;
        private Instant createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public boolean isOnline() { return online; }
        public void setOnline(boolean online) { this.online = online; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateUserRequest {
        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không đúng định dạng")
        private String email;

        @NotBlank(message = "Họ và tên không được để trống")
        @Size(min = 2, max = 100, message = "Họ tên phải từ 2 đến 100 ký tự")
        private String fullName;

        @NotBlank(message = "Mật khẩu không được để trống")
        @Size(min = 6, max = 50, message = "Mật khẩu phải từ 6 đến 50 ký tự")
        private String password;

        @NotNull(message = "Vai trò không được để trống")
        private Role role;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
    }

    public static class UpdateRoleRequest {
        @NotNull(message = "Vai trò không được để trống")
        private Role role;

        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
    }

    public static class UpdateStatusRequest {
        @NotBlank(message = "Trạng thái không được để trống")
        private String status;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
