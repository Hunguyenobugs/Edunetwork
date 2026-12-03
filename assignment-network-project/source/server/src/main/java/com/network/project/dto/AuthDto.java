package com.network.project.dto;

import com.network.project.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AuthDto {

    public static class LoginRequest {
        @NotBlank(message = "Email khong duoc de trong")
        @Email(message = "Email khong dung dinh dang")
        private String email;

        @NotBlank(message = "Mat khau khong duoc de trong")
        private String password;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegisterRequest {
        @NotBlank(message = "Email khong duoc de trong")
        @Email(message = "Email khong dung dinh dang")
        private String email;

        @NotBlank(message = "Ho va ten khong duoc de trong")
        @Size(min = 2, max = 100, message = "Ho ten phai tu 2 den 100 ky tu")
        private String fullName;

        @NotBlank(message = "Mat khau khong duoc de trong")
        @Size(min = 6, max = 50, message = "Mat khau phai tu 6 den 50 ky tu")
        private String password;

        @NotNull(message = "Vai tro khong duoc de trong")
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

    public static class ChangePasswordRequest {
        @NotBlank(message = "Mat khau cu khong duoc de trong")
        private String oldPassword;

        @NotBlank(message = "Mat khau moi khong duoc de trong")
        @Size(min = 6, max = 50, message = "Mat khau phai tu 6 den 50 ky tu")
        private String newPassword;

        public String getOldPassword() { return oldPassword; }
        public void setOldPassword(String oldPassword) { this.oldPassword = oldPassword; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public static class UserResponse {
        private Long id;
        private String email;
        private String fullName;
        private Role role;

        public UserResponse() {}
        public UserResponse(Long id, String email, String fullName, Role role) {
            this.id = id;
            this.email = email;
            this.fullName = fullName;
            this.role = role;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
    }

    public static class LoginResponse {
        private String accessToken;
        private UserResponse user;

        public LoginResponse() {}
        public LoginResponse(String accessToken, UserResponse user) {
            this.accessToken = accessToken;
            this.user = user;
        }

        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
        public UserResponse getUser() { return user; }
        public void setUser(UserResponse user) { this.user = user; }
    }
}
