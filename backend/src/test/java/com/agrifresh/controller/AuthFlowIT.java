package com.agrifresh.controller;

import com.agrifresh.dto.LoginRequest;
import com.agrifresh.dto.RegisterRequest;
import com.agrifresh.entity.User;
import com.agrifresh.repository.AbstractMySQLSpringBootIntegrationTest;
import com.agrifresh.repository.UserRepository;
import com.agrifresh.security.JwtProperties;
import com.agrifresh.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthFlowIT extends AbstractMySQLSpringBootIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private JwtProperties jwtProperties;

    @Test
    @DisplayName("1 & 17 & 22 & 23: Successful farmer registration assigns FARMER role and never returns password")
    void testSuccessfulFarmerRegistration() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .fullName("Suraj Patel")
                .phoneNumber("9876500001")
                .email("suraj@agrifresh.com")
                .password("farmerPass123")
                .preferredLanguage("hi")
                .build();

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.userId", notNullValue()))
                .andExpect(jsonPath("$.fullName", is("Suraj Patel")))
                .andExpect(jsonPath("$.phoneNumber", is("+919876500001")))
                .andExpect(jsonPath("$.email", is("suraj@agrifresh.com")))
                .andExpect(jsonPath("$.preferredLanguage", is("hi")))
                .andExpect(jsonPath("$.roles", contains("FARMER")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        // Verify user in DB
        User userInDb = userRepository.findByPhoneNumber("+919876500001").orElseThrow();
        assertThat(userInDb.getFullName()).isEqualTo("Suraj Patel");
        assertThat(userInDb.getPasswordHash()).isNotBlank();
        assertThat(passwordEncoder.matches("farmerPass123", userInDb.getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("2 & 26: Duplicate phone registration returns 409 Conflict")
    void testDuplicatePhoneRegistrationReturns409() throws Exception {
        RegisterRequest request1 = RegisterRequest.builder()
                .fullName("Farmer One")
                .phoneNumber("9876500002")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated());

        RegisterRequest request2 = RegisterRequest.builder()
                .fullName("Farmer Two")
                .phoneNumber("9876500002") // Same phone number
                .password("password456")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.error", is("Conflict")))
                .andExpect(jsonPath("$.message", is("Phone number is already registered")));
    }

    @Test
    @DisplayName("3: Invalid phone number returns 400 Bad Request")
    void testInvalidPhoneReturns400() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Test User")
                .phoneNumber("123") // Obviously invalid
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    @DisplayName("4: Invalid email returns 400 Bad Request")
    void testInvalidEmailReturns400() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Test User")
                .phoneNumber("9876500004")
                .email("not-a-valid-email")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    @DisplayName("5: Short/Invalid password returns 400 Bad Request")
    void testInvalidPasswordReturns400() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Test User")
                .phoneNumber("9876500005")
                .password("123") // Too short (<6 chars)
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    @DisplayName("6 & 22 & 23: Successful login generates valid JWT and returns safe user details")
    void testSuccessfulLogin() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .fullName("Anil Kumar")
                .phoneNumber("9876500006")
                .password("correctPassword123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        LoginRequest loginRequest = LoginRequest.builder()
                .phoneNumber("9876500006")
                .password("correctPassword123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.fullName", is("Anil Kumar")))
                .andExpect(jsonPath("$.phoneNumber", is("+919876500006")))
                .andExpect(jsonPath("$.roles", contains("FARMER")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("7 & 24: Login with wrong password returns 401 with generic message")
    void testLoginWrongPasswordReturns401() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .fullName("Sunita Devi")
                .phoneNumber("9876500007")
                .password("correctPassword123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        LoginRequest loginRequest = LoginRequest.builder()
                .phoneNumber("9876500007")
                .password("wrongPassword123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("Unauthorized")))
                .andExpect(jsonPath("$.message", is("Invalid credentials")));
    }

    @Test
    @DisplayName("8 & 24: Login with unknown phone number returns 401 with generic message")
    void testLoginUnknownPhoneReturns401() throws Exception {
        LoginRequest loginRequest = LoginRequest.builder()
                .phoneNumber("9999999999") // Non-existent phone
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", is("Invalid credentials")));
    }

    @Test
    @DisplayName("9: Inactive user cannot login")
    void testInactiveUserCannotLogin() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .fullName("Inactive Farmer")
                .phoneNumber("9876500009")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        // Deactivate user in DB
        User user = userRepository.findByPhoneNumber("+919876500009").orElseThrow();
        user.setActive(false);
        userRepository.save(user);

        LoginRequest loginRequest = LoginRequest.builder()
                .phoneNumber("9876500009")
                .password("password123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", is("Invalid credentials")));
    }

    @Test
    @DisplayName("15 & 22 & 23: GET /api/auth/me with valid JWT returns current user details")
    void testGetMeWithValidJwt() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .fullName("Priya Reddy")
                .phoneNumber("9876500015")
                .email("priya@agrifresh.com")
                .password("password123")
                .preferredLanguage("te")
                .build();

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseStr = regResult.getResponse().getContentAsString();
        Map<?, ?> map = objectMapper.readValue(responseStr, Map.class);
        String token = (String) map.get("accessToken");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.fullName", is("Priya Reddy")))
                .andExpect(jsonPath("$.phoneNumber", is("+919876500015")))
                .andExpect(jsonPath("$.email", is("priya@agrifresh.com")))
                .andExpect(jsonPath("$.preferredLanguage", is("te")))
                .andExpect(jsonPath("$.roles", contains("FARMER")))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("16 & 24: GET /api/auth/me without JWT returns 401 Unauthorized")
    void testGetMeWithoutJwtReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    @DisplayName("12: GET /api/auth/me with expired JWT returns 401 Unauthorized")
    void testGetMeWithExpiredJwtReturns401() throws Exception {
        JwtProperties expiredProps = new JwtProperties();
        expiredProps.setSecret(jwtProperties.getSecret());
        expiredProps.setExpirationMinutes(-10); // Expired

        JwtTokenProvider expiredProvider = new JwtTokenProvider(expiredProps);
        String expiredToken = expiredProvider.generateToken(
                UUID.randomUUID(),
                "+919876500012",
                "Expired User",
                List.of(new SimpleGrantedAuthority("ROLE_FARMER"))
        );

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    @DisplayName("13 & 14: GET /api/auth/me with malformed or invalid signature JWT returns 401")
    void testGetMeWithMalformedOrInvalidSignatureJwtReturns401() throws Exception {
        // Malformed token
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer malformed.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        // Invalid signature
        JwtProperties invalidProps = new JwtProperties();
        invalidProps.setSecret("wrong-secret-key-that-is-at-least-256-bits-long-and-different!");
        JwtTokenProvider invalidProvider = new JwtTokenProvider(invalidProps);
        String tamperedToken = invalidProvider.generateToken(
                UUID.randomUUID(),
                "+919876500014",
                "Tampered User",
                List.of(new SimpleGrantedAuthority("ROLE_FARMER"))
        );

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    @DisplayName("19 & 20 & 21: Public registration cannot create ADMIN, AGRICULTURAL_OFFICER, or FPO_MANAGER roles")
    void testPublicRegistrationCannotEscalateRoles() throws Exception {
        // Pass JSON payload with attempted role escalation fields
        String payloadWithAdminRole = """
                {
                    "fullName": "Hacker Admin",
                    "phoneNumber": "9876500019",
                    "password": "password123",
                    "role": "ADMIN",
                    "roles": ["ADMIN", "AGRICULTURAL_OFFICER", "FPO_MANAGER"]
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadWithAdminRole))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles", contains("FARMER")))
                .andReturn();

        User registeredUser = userRepository.findByPhoneNumber("+919876500019").orElseThrow();
        assertThat(registeredUser.getRoles()).extracting("name").containsExactly("FARMER");
    }
}
