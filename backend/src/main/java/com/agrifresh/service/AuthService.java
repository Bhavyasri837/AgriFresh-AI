package com.agrifresh.service;

import com.agrifresh.dto.AuthResponse;
import com.agrifresh.dto.CurrentUserResponse;
import com.agrifresh.dto.LoginRequest;
import com.agrifresh.dto.RegisterRequest;

import java.util.UUID;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    CurrentUserResponse getCurrentUser(UUID userId);
}
