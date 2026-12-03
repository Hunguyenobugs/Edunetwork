package com.network.project.service;

import com.network.project.dto.AuthDto;
import com.network.project.entity.User;
import com.network.project.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AuthDto.UserResponse getProfile(User user) {
        return new AuthDto.UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }

    @Transactional
    public AuthDto.UserResponse updateProfile(User user, String newFullName) {
        user.setFullName(newFullName.trim());
        User updated = userRepository.save(user);
        return new AuthDto.UserResponse(updated.getId(), updated.getEmail(), updated.getFullName(), updated.getRole());
    }
}
