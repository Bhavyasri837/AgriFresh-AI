package com.agrifresh.service;

import com.agrifresh.dto.AuthResponse;
import com.agrifresh.dto.LoginRequest;
import com.agrifresh.dto.RegisterRequest;
import com.agrifresh.entity.Role;
import com.agrifresh.entity.User;
import com.agrifresh.exception.DuplicateResourceException;
import com.agrifresh.exception.InvalidCredentialsException;
import com.agrifresh.repository.RoleRepository;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceUnitTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    private Role farmerRole;

    @BeforeEach
    void setUp() {
        farmerRole = new Role();
        farmerRole.setId(1L);
        farmerRole.setName("FARMER");
    }

    @Test
    void testSuccessfulFarmerRegistration() {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Ramesh Kumar")
                .phoneNumber("9876543210")
                .email("ramesh@example.com")
                .password("securePassword123")
                .preferredLanguage("hi")
                .build();

        when(userRepository.existsByPhoneNumber("+919876543210")).thenReturn(false);
        when(roleRepository.findByName("FARMER")).thenReturn(Optional.of(farmerRole));
        when(passwordEncoder.encode("securePassword123")).thenReturn("encodedPasswordHash");

        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setFullName("Ramesh Kumar");
        savedUser.setPhoneNumber("+919876543210");
        savedUser.setEmail("ramesh@example.com");
        savedUser.setPasswordHash("encodedPasswordHash");
        savedUser.setPreferredLanguage("hi");
        savedUser.setActive(true);
        savedUser.setRoles(Set.of(farmerRole));

        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtTokenProvider.generateToken(any(), any(), any(), any())).thenReturn("mockJwtToken");

        AuthResponse response = authService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mockJwtToken");
        assertThat(response.getPhoneNumber()).isEqualTo("+919876543210");
        assertThat(response.getRoles()).containsExactly("FARMER");

        verify(userRepository).save(any(User.class));
    }

    @Test
    void testDuplicatePhoneRegistration() {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Duplicate User")
                .phoneNumber("9876543210")
                .password("password123")
                .build();

        when(userRepository.existsByPhoneNumber("+919876543210")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Phone number is already registered");
    }

    @Test
    void testLoginUnknownPhone() {
        LoginRequest request = LoginRequest.builder()
                .phoneNumber("9876543210")
                .password("password123")
                .build();

        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void testLoginWrongPassword() {
        LoginRequest request = LoginRequest.builder()
                .phoneNumber("9876543210")
                .password("wrongPassword")
                .build();

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setPhoneNumber("+919876543210");
        user.setPasswordHash("correctHash");
        user.setActive(true);

        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPassword", "correctHash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void testLoginInactiveUser() {
        LoginRequest request = LoginRequest.builder()
                .phoneNumber("9876543210")
                .password("password123")
                .build();

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setPhoneNumber("+919876543210");
        user.setPasswordHash("correctHash");
        user.setActive(false);

        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");
    }
}
