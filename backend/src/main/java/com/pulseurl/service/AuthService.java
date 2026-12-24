package com.pulseurl.service;

import com.pulseurl.dto.request.LoginRequest;
import com.pulseurl.dto.request.RegisterRequest;
import com.pulseurl.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}
