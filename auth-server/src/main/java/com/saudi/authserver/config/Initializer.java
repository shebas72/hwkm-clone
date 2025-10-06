package com.saudi.authserver.config;

import com.saudi.authserver.model.UserEntity;
import com.saudi.authserver.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class Initializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public Initializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.findById(UUID.fromString("dc2e5645-f552-4f30-a741-910f1079d48d")).isEmpty()) {
            UserEntity superAdmin = new UserEntity(UUID.fromString("dc2e5645-f552-4f30-a741-910f1079d48d"),
                    "superadmin",
                    passwordEncoder.encode("superadmin123"), // Default password
                    "ROLE_SUPERADMIN",null
            );
            userRepository.save(superAdmin);
        }
    }
}