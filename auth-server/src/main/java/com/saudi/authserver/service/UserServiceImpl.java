package com.saudi.authserver.service;

import com.saudi.authserver.exception.UserAlreadyExistsException;
import com.saudi.authserver.exception.UserNotFoundException;
import com.saudi.authserver.exception.UnauthorizedException;
import com.saudi.authserver.model.UserEntity;
import com.saudi.authserver.model.UserRequest;
import com.saudi.authserver.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserEntity createUser(UserRequest userRequest, String requestingUser) {
        validateSuperAdmin(requestingUser);

        if (userRepository.findByUsername(userRequest.getUsername()).isPresent()) {
            throw new UserAlreadyExistsException("User already exists: " + userRequest.getUsername());
        }

        String role = "ROLE_" + userRequest.getRole().toUpperCase();
        UserEntity user = new UserEntity(
                userRequest.getUsername(),
                passwordEncoder.encode(userRequest.getPassword()),
                role,
                UUID.fromString(requestingUser)
        );
        return userRepository.save(user);
    }

    @Override
    public UserEntity updateUser(String username, UserRequest userRequest, String requestingUser) {
        validateSuperAdmin(requestingUser);

        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));

        user.setPassword(passwordEncoder.encode(userRequest.getPassword()));
        user.setRoles("ROLE_" + userRequest.getRole().toUpperCase());
        return userRepository.save(user);
    }

    @Override
    public void deleteUser(String username, String requestingUser) {
        validateSuperAdmin(requestingUser);

        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));
        userRepository.delete(user);
    }

    private void validateSuperAdmin(String requestingUser) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isSuperAdmin = authentication.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_SUPERADMIN"));
        if (!isSuperAdmin) {
            throw new UnauthorizedException("Only superadmin can perform this operation");
        }
    }
}