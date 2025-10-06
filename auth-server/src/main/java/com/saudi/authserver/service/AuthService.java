package com.saudi.authserver.service;

import com.saudi.authserver.model.AuthResponse;
import com.saudi.authserver.model.LoginRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;

import java.util.Map;

public interface AuthService {
    AuthResponse login(LoginRequest request, HttpServletResponse response);
    Map<String, Object> logout(String cookieAccessToken, String authorizationHeader, Authentication authentication, HttpServletResponse response);
}
