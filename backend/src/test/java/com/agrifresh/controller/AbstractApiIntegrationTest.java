package com.agrifresh.controller;

import com.agrifresh.dto.RegisterRequest;
import com.agrifresh.repository.AbstractMySQLSpringBootIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared base for Phase 3 controller integration tests (farms, crop batches, batch
 * images, environmental readings, crop profiles). Provides the same full-application-
 * context + real-MySQL Testcontainers setup as {@code AuthFlowIT}, plus a small helper
 * to register a farmer through the real HTTP registration flow and get back a usable
 * JWT - since every Phase 3 endpoint requires authentication and most enforce
 * per-user ownership, tests need real, distinct authenticated users rather than mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class AbstractApiIntegrationTest extends AbstractMySQLSpringBootIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected record AuthedUser(String token, UUID userId) {
    }

    /** Registers a brand-new FARMER via the real /api/auth/register flow and returns their JWT + id. */
    protected AuthedUser registerFarmer(String phoneNumber, String fullName) throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .fullName(fullName)
                .phoneNumber(phoneNumber)
                .password("password123")
                .build();

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> body = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        String token = (String) body.get("accessToken");
        UUID userId = UUID.fromString((String) body.get("userId"));
        return new AuthedUser(token, userId);
    }

    protected String bearer(AuthedUser user) {
        return "Bearer " + user.token();
    }
}
