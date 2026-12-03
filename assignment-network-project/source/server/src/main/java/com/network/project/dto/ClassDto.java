package com.network.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public class ClassDto {

    public static class CreateClassRequest {
        @NotBlank(message = "Ten lop hoc khong duoc de trong")
        @Size(min = 2, max = 200, message = "Ten lop phai tu 2 den 200 ky tu")
        private String name;

        private String description;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class UpdateClassRequest {
        @NotBlank(message = "Ten lop hoc khong duoc de trong")
        @Size(min = 2, max = 200, message = "Ten lop phai tu 2 den 200 ky tu")
        private String name;

        private String description;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class JoinClassRequest {
        @NotBlank(message = "Ma lop khong duoc de trong")
        private String code;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class MemberDto {
        private Long id;
        private String email;
        private String fullName;
        private Instant joinedAt;
        private boolean online;

        public MemberDto() {}
        public MemberDto(Long id, String email, String fullName, Instant joinedAt) {
            this(id, email, fullName, joinedAt, false);
        }

        public MemberDto(Long id, String email, String fullName, Instant joinedAt, boolean online) {
            this.id = id;
            this.email = email;
            this.fullName = fullName;
            this.joinedAt = joinedAt;
            this.online = online;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public Instant getJoinedAt() { return joinedAt; }
        public void setJoinedAt(Instant joinedAt) { this.joinedAt = joinedAt; }
        public boolean isOnline() { return online; }
        public void setOnline(boolean online) { this.online = online; }
    }

    public static class ClassResponse {
        private Long id;
        private String code;
        private String name;
        private String description;
        private Long teacherId;
        private String teacherName;
        private String teacherEmail;
        private boolean allowEnrollment;
        private int studentCount;
        private Instant createdAt;

        public ClassResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getTeacherId() { return teacherId; }
        public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
        public String getTeacherName() { return teacherName; }
        public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
        public String getTeacherEmail() { return teacherEmail; }
        public void setTeacherEmail(String teacherEmail) { this.teacherEmail = teacherEmail; }
        public boolean isAllowEnrollment() { return allowEnrollment; }
        public void setAllowEnrollment(boolean allowEnrollment) { this.allowEnrollment = allowEnrollment; }
        public int getStudentCount() { return studentCount; }
        public void setStudentCount(int studentCount) { this.studentCount = studentCount; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class ClassDetailResponse {
        private ClassResponse classInfo;
        private List<MemberDto> teachers;
        private List<MemberDto> students;
        private String qrCodeBase64;
        private String joinUrl;

        public ClassDetailResponse() {}

        public ClassResponse getClassInfo() { return classInfo; }
        public void setClassInfo(ClassResponse classInfo) { this.classInfo = classInfo; }
        public List<MemberDto> getTeachers() { return teachers; }
        public void setTeachers(List<MemberDto> teachers) { this.teachers = teachers; }
        public List<MemberDto> getStudents() { return students; }
        public void setStudents(List<MemberDto> students) { this.students = students; }
        public String getQrCodeBase64() { return qrCodeBase64; }
        public void setQrCodeBase64(String qrCodeBase64) { this.qrCodeBase64 = qrCodeBase64; }
        public String getJoinUrl() { return joinUrl; }
        public void setJoinUrl(String joinUrl) { this.joinUrl = joinUrl; }
    }
}
