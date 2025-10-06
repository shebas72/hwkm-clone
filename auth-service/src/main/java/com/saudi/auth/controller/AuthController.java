package com.saudi.auth.controller;

import com.saudi.common.dto.UserDTO;
import com.saudi.auth.service.KeycloakUserService;
import org.springframework.web.bind.annotation.*;



@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final KeycloakUserService keycloakUserService;

    public AuthController(KeycloakUserService keycloakUserService) {
        this.keycloakUserService = keycloakUserService;
    }

    @GetMapping("/dashboard")
    public UserDTO getCurrentUser() {
//        log.info("it have access here");
        return keycloakUserService.getCurrentUser();
    }

}