package com.saudi.authserver.controller;

import com.saudi.authserver.model.UserEntity;
import com.saudi.authserver.model.UserRequest;
import com.saudi.authserver.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/add/user")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<UserEntity> createUser(@RequestBody UserRequest userRequest) {
        String requestingUser = SecurityContextHolder.getContext().getAuthentication().getName();
        UserEntity user = userService.createUser(userRequest, requestingUser);
        return ResponseEntity.ok(user);
    }

    @PutMapping("/{username}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<UserEntity> updateUser(@PathVariable String username, @RequestBody UserRequest userRequest) {
        String requestingUser = SecurityContextHolder.getContext().getAuthentication().getName();
        UserEntity user = userService.updateUser(username, userRequest, requestingUser);
        return ResponseEntity.ok(user);
    }

    @DeleteMapping("/{username}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteUser(@PathVariable String username) {
        String requestingUser = SecurityContextHolder.getContext().getAuthentication().getName();
        userService.deleteUser(username, requestingUser);
        Map<String,String> response = new HashMap<>();
        response.put("status", "deleted successfully");
        return ResponseEntity.ok(response);
    }
}