package com.agrifresh.service;

import com.agrifresh.dto.AuthResponse;
import com.agrifresh.dto.CurrentUserResponse;
import com.agrifresh.dto.LoginRequest;
import com.agrifresh.dto.RegisterRequest;
import com.agrifresh.entity.Role;
import com.agrifresh.entity.User;
import com.agrifresh.exception.DuplicateResourceException;
import com.agrifresh.exception.InvalidCredentialsException;
import com.agrifresh.exception.ResourceNotFoundException;
import com.agrifresh.repository.RoleRepository;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.CustomUserDetails;
import com.agrifresh.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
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
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedPhone = PhoneUtils.normalizePhoneNumber(request.getPhoneNumber());

        User user = userRepository.findByPhoneNumber(normalizedPhone)
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.isActive()) {
            throw new InvalidCredentialsException("Invalid credentials");
        }

        if (!StringUtils.hasText(user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid credentials");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid credentials");
        }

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
}
