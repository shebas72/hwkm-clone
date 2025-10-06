package com.saudi.auth.service;

import com.saudi.common.dto.UserDTO;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class KeycloakUserService {

    private final Keycloak keycloak;

    @Value("${keycloak.realm}")
    private String realm;

    public KeycloakUserService(Keycloak keycloak) {
        this.keycloak = keycloak;
    }

    public UserDTO getCurrentUser() {
        try {
            // Get JWT from SecurityContext
            Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            String userId = jwt.getSubject();
            log.info("JWT Subject (userId): {}" ,userId);
            log.info("JWT Claims: {}" , jwt.getClaims());

            // Fetch user from Keycloak
            UserRepresentation user = keycloak.realm(realm).users().get(userId).toRepresentation();
            log.info("UserRepresentation: {} , Email: {}" , user.getUsername() ,user.getEmail());

            // Fetch realm role mappings
            List<RoleRepresentation> roleMappings = keycloak.realm(realm).users().get(userId).roles().realmLevel().listEffective();
            List<String> roles = roleMappings.stream()
                    .map(RoleRepresentation::getName)
                    .collect(Collectors.toList());
            log.info("Roles fetched from Keycloak: {}" , roles);

            // Fallback: Extract roles from JWT if Keycloak Admin Client fails
            if (roles.isEmpty()) {
                Map<String, Object> realmAccess = (Map<String, Object>) jwt.getClaims().getOrDefault("realm_access", Collections.emptyMap());
                roles = (List<String>) realmAccess.getOrDefault("roles", Collections.emptyList());
                log.info("Roles from JWT: {}" , roles);
            }

            UserDTO userDTO = new UserDTO();
            userDTO.setId(user.getId());
            userDTO.setUsername(user.getUsername());
            userDTO.setEmail(user.getEmail());
            userDTO.setRoles(roles.isEmpty() ? Collections.emptyList() : roles);
            return userDTO;
        } catch (Exception e) {
            log.error("Error fetching user or roles: {}" , e.getMessage());
            throw new RuntimeException("Failed to fetch user data from Keycloak", e);
        }
    }
}