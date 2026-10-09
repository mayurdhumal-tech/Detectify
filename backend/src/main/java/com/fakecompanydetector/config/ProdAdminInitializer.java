package com.fakecompanydetector.config;

import com.fakecompanydetector.entity.User;
import com.fakecompanydetector.entity.enums.Role;
import com.fakecompanydetector.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Optional;

@Slf4j
@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProdAdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            return;
        }

        if (adminPassword.length() < 12) {
            log.warn("ADMIN_PASSWORD must be at least 12 characters. Admin account setup skipped.");
            return;
        }

        Optional<User> optionalUser = userRepository.findByEmail(adminEmail);
        
        if (optionalUser.isPresent()) {
            User existingUser = optionalUser.get();
            if (existingUser.getRole() != Role.ADMIN) {
                existingUser.setRole(Role.ADMIN);
                userRepository.save(existingUser);
                log.info("Existing user account role upgraded to ADMIN.");
            }
        } else {
            User newAdmin = User.builder()
                    .email(adminEmail)
                    .passwordHash(passwordEncoder.encode(adminPassword))
                    .role(Role.ADMIN)
                    .isSuspended(false)
                    .build();
            userRepository.save(newAdmin);
            log.info("New admin account created successfully.");
        }
    }
}
