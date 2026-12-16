package com.urbansync.service;

import com.urbansync.dto.AuthResponse;
import com.urbansync.dto.LoginRequest;
import com.urbansync.dto.RegisterRequest;
import com.urbansync.dto.UserResponse;
import com.urbansync.entity.Role;
import com.urbansync.entity.User;
import com.urbansync.exception.BadRequestException;
import com.urbansync.exception.ConflictException;
import com.urbansync.exception.ResourceNotFoundException;
import com.urbansync.repository.UserRepository;
import com.urbansync.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerCitizen(RegisterRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ConflictException("An account with this Email ID already exists.");
        }

        String normalizedContact = normalizeContact(request.contact());

        User user = new User();
        user.setId(generateNextUserId());
        user.setRole(Role.USER);
        user.setName(request.name().trim());
        user.setEmail(cleanEmail);
        user.setContact(normalizedContact);
        user.setAddress(request.address().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);

        return new AuthResponse(
                token,
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                UserResponse.from(saved),
                "Registration successful (" + saved.getContact() + ")!"
        );
    }

    public AuthResponse login(LoginRequest request) {
        String cleanEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(cleanEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(cleanEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                UserResponse.from(user),
                "Login successful."
        );
    }

    public UserResponse getCurrentUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return UserResponse.from(user);
    }

    public static String normalizeContact(String rawContact) {
        if (rawContact == null) {
            throw new BadRequestException("Please enter a valid 10-digit mobile number.");
        }
        String digits = rawContact.replaceAll("\\D", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        if (digits.length() != 10) {
            throw new BadRequestException("Please enter a valid 10-digit Indian mobile number after +91.");
        }
        return "+91" + digits;
    }

    private synchronized String generateNextUserId() {
        int max = 100;
        for (User existing : userRepository.findAll()) {
            String id = existing.getId();
            if (id != null && id.startsWith("USR-")) {
                try {
                    int num = Integer.parseInt(id.substring(4));
                    if (num > max) {
                        max = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String candidate = "USR-" + (max + 1);
        if (userRepository.existsById(candidate)) {
            return "USR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        return candidate;
    }
}
