package com.saudi.authserver.controller;

import com.saudi.authserver.model.AuthResponse;
import com.saudi.authserver.model.LoginRequest;
import com.saudi.authserver.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletResponse response) {
        return ResponseEntity.ok(authService.login(request, response));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @CookieValue(name = "access_token", required = false) String cookieAccessToken,
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            Authentication authentication,
            HttpServletResponse response) {
        Map<String, Object> logout = authService.logout(cookieAccessToken, authorizationHeader, authentication, response);
        return ResponseEntity.ok().body(logout);
    }
}
