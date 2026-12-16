package com.urbansync.service;

import com.urbansync.dto.UpdateProfileRequest;
import com.urbansync.dto.UserResponse;
import com.urbansync.entity.User;
import com.urbansync.exception.ConflictException;
import com.urbansync.exception.ResourceNotFoundException;
import com.urbansync.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse getProfile(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(String userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        String cleanEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(cleanEmail, userId)) {
            throw new ConflictException("Another account already uses this Email ID.");
        }

        user.setName(request.name().trim());
        user.setEmail(cleanEmail);
        user.setContact(AuthService.normalizeContact(request.contact()));
        user.setAddress(request.address().trim());

        User saved = userRepository.save(user);
        return UserResponse.from(saved);
    }
}
