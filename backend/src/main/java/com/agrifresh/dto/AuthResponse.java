package com.agrifresh.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;
    private UUID userId;
    private String fullName;
    private String phoneNumber;
    private String email;
    private Set<String> roles;
    private String preferredLanguage;
}
