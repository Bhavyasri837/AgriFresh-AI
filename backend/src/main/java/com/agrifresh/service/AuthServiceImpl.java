package com.agrifresh.service;

import com.agrifresh.dto.AuthResponse;
import com.agrifresh.dto.CurrentUserResponse;
import com.agrifresh.dto.LoginRequest;
import com.agrifresh.dto.RegisterRequest;
import com.agrifresh.entity.AuditLog;
import com.agrifresh.entity.Role;
import com.agrifresh.entity.User;
import com.agrifresh.exception.DuplicateResourceException;
import com.agrifresh.exception.InvalidCredentialsException;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.AuditLogRepository;
import com.agrifresh.repository.RoleRepository;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           AuditLogRepository auditLogRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!PhoneUtils.isValidPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Invalid phone number format");
        }

        String normalizedPhone = PhoneUtils.normalizePhoneNumber(request.getPhoneNumber());

        if (userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw new DuplicateResourceException("Phone number is already registered");
        }

        // Public registration ALWAYS assigns the FARMER role.
        Role farmerRole = roleRepository.findByName("FARMER")
                .orElseThrow(() -> new IllegalStateException("FARMER role not found in database"));

        String passwordHash = passwordEncoder.encode(request.getPassword());
        String language = StringUtils.hasText(request.getPreferredLanguage()) ? request.getPreferredLanguage().trim() : "en";

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setPhoneNumber(normalizedPhone);
        user.setEmail(StringUtils.hasText(request.getEmail()) ? request.getEmail().trim().toLowerCase() : null);
        user.setPasswordHash(passwordHash);
        user.setPreferredLanguage(language);
        user.setActive(true);
        user.setRoles(Set.of(farmerRole));

        User savedUser = userRepository.save(user);

        createAuditLog(savedUser, "USER_REGISTERED", "User", savedUser.getId().toString(), "Farmer registered successfully");

        CustomUserDetails userDetails = new CustomUserDetails(savedUser);
        String token = jwtTokenProvider.generateToken(
                savedUser.getId(),
                savedUser.getPhoneNumber(),
                savedUser.getFullName(),
                userDetails.getAuthorities()
        );

        Set<String> roleNames = savedUser.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .accessToken(token)
                .userId(savedUser.getId())
                .fullName(savedUser.getFullName())
                .phoneNumber(savedUser.getPhoneNumber())
                .email(savedUser.getEmail())
                .roles(roleNames)
                .preferredLanguage(savedUser.getPreferredLanguage())
                .build();
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedPhone = PhoneUtils.normalizePhoneNumber(request.getPhoneNumber());

        User user = userRepository.findByPhoneNumber(normalizedPhone).orElse(null);

        if (user == null) {
            createAuditLog(null, "LOGIN_FAILED", "User", normalizedPhone, "Unknown phone number");
            throw new InvalidCredentialsException("Invalid credentials");
        }

        if (!user.isActive()) {
            createAuditLog(user, "LOGIN_FAILED", "User", user.getId().toString(), "Account is inactive");
            throw new InvalidCredentialsException("Invalid credentials");
        }

        if (!StringUtils.hasText(user.getPasswordHash()) || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            createAuditLog(user, "LOGIN_FAILED", "User", user.getId().toString(), "Password mismatch");
            throw new InvalidCredentialsException("Invalid credentials");
        }

        createAuditLog(user, "LOGIN_SUCCESS", "User", user.getId().toString(), "Successful login");

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String token = jwtTokenProvider.generateToken(
                user.getId(),
                user.getPhoneNumber(),
                user.getFullName(),
                userDetails.getAuthorities()
        );

        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .accessToken(token)
                .userId(user.getId())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .roles(roleNames)
                .preferredLanguage(user.getPreferredLanguage())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.isActive()) {
            throw new InvalidCredentialsException("User account is inactive");
        }

        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return CurrentUserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .preferredLanguage(user.getPreferredLanguage())
                .roles(roleNames)
                .build();
    }

    private void createAuditLog(User user, String action, String entityType, String entityId, String details) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setUser(user);
            auditLog.setAction(action);
            auditLog.setEntityType(entityType);
            auditLog.setEntityId(entityId);
            auditLog.setDetails(details);
            auditLog.setOccurredAt(Instant.now());
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            // Audit logging should never prevent authentication execution from completing
        }
    }
}
