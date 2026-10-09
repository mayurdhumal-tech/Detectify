package com.fakecompanydetector.config;

import com.fakecompanydetector.entity.User;
import com.fakecompanydetector.entity.enums.Role;
import com.fakecompanydetector.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdAdminInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private ProdAdminInitializer initializer;

    @Captor
    private ArgumentCaptor<User> userCaptor;

    @BeforeEach
    void setUp() {
        // Clear variables before each test
        ReflectionTestUtils.setField(initializer, "adminEmail", "");
        ReflectionTestUtils.setField(initializer, "adminPassword", "");
    }

    @Test
    void shouldDoNothingIfEmailIsMissing() {
        ReflectionTestUtils.setField(initializer, "adminEmail", "");
        ReflectionTestUtils.setField(initializer, "adminPassword", "SecurePassword123!");

        initializer.run();

        verify(userRepository, never()).findByEmail(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldDoNothingIfPasswordIsMissing() {
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "");

        initializer.run();

        verify(userRepository, never()).findByEmail(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldSkipIfPasswordTooShort() {
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "shortpass");

        initializer.run();

        verify(userRepository, never()).findByEmail(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldCreateAdminIfUserDoesNotExist() {
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "SecurePassword123!");

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("SecurePassword123!")).thenReturn("hashedPassword");

        initializer.run();

        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("admin@example.com", savedUser.getEmail());
        assertEquals("hashedPassword", savedUser.getPasswordHash());
        assertEquals(Role.ADMIN, savedUser.getRole());
        assertFalse(savedUser.getIsSuspended());
    }

    @Test
    void shouldUpgradeExistingUserWithoutChangingPassword() {
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "SecurePassword123!");

        User existingUser = User.builder()
                .email("admin@example.com")
                .passwordHash("oldHash")
                .role(Role.USER)
                .build();

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existingUser));

        initializer.run();

        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("admin@example.com", savedUser.getEmail());
        assertEquals("oldHash", savedUser.getPasswordHash());
        assertEquals(Role.ADMIN, savedUser.getRole());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void shouldDoNothingIfExistingUserIsAlreadyAdmin() {
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
        ReflectionTestUtils.setField(initializer, "adminPassword", "SecurePassword123!");

        User existingUser = User.builder()
                .email("admin@example.com")
                .passwordHash("oldHash")
                .role(Role.ADMIN)
                .build();

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existingUser));

        initializer.run();

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }
}
