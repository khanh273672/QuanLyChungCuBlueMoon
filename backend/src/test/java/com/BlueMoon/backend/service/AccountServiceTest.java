package com.BlueMoon.backend.service;

import com.BlueMoon.backend.model.User;
import com.BlueMoon.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
    @Mock private UserRepository users;
    @Mock private PasswordEncoder passwords;
    @InjectMocks private AccountService accounts;

    private final User user = new User();

    @BeforeEach
    void prepareAccount() {
        user.setId(12L);
        user.setUsername("viewer");
        user.setFullName("Cư dân mẫu");
        user.setEmail("viewer@example.test");
        user.setPhone("0900000120");
        user.setPassword("old-encoded-password");
    }

    @Test
    void updateFullNameKeepsUsernameAndPassword() {
        when(users.findByUsernameForUpdate("viewer")).thenReturn(Optional.of(user));
        when(users.saveAndFlush(user)).thenReturn(user);

        var result = accounts.update("viewer",
                new AccountService.ProfileUpdate("Tên mới", user.getEmail(), user.getPhone(), null));

        assertEquals("Tên mới", result.fullName());
        assertEquals("viewer", result.username());
        assertEquals("old-encoded-password", user.getPassword());
        verifyNoInteractions(passwords);
    }

    @Test
    void changingEmailRequiresTheCurrentPassword() {
        when(users.findByUsernameForUpdate("viewer")).thenReturn(Optional.of(user));

        var error = assertThrows(ResponseStatusException.class, () -> accounts.update("viewer",
                new AccountService.ProfileUpdate("Tên mới", "new@example.test", user.getPhone(), null)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("viewer@example.test", user.getEmail());
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void cannotChangePasswordWithIncorrectCurrentPassword() {
        when(users.findByUsernameForUpdate("viewer")).thenReturn(Optional.of(user));
        when(passwords.matches("wrong-password", user.getPassword())).thenReturn(false);

        var error = assertThrows(ResponseStatusException.class, () -> accounts.changePassword("viewer",
                new AccountService.PasswordChange("wrong-password", "replacement-password")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("old-encoded-password", user.getPassword());
        verify(passwords, never()).encode(any());
    }

    @Test
    void currentPasswordCannotBeUsedAsTheReplacement() {
        when(users.findByUsernameForUpdate("viewer")).thenReturn(Optional.of(user));
        when(passwords.matches("same-password", user.getPassword())).thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> accounts.changePassword("viewer",
                new AccountService.PasswordChange("same-password", "same-password")));

        verify(passwords, never()).encode(any());
    }

    @Test
    void rejectsUnicodePasswordThatExceedsBcryptByteLimit() {
        assertThrows(ResponseStatusException.class, () -> accounts.changePassword("viewer",
                new AccountService.PasswordChange("old-password", "ắ".repeat(25))));

        verifyNoInteractions(users, passwords);
    }

    @Test
    void successfulChangeStoresTheEncodedReplacement() {
        when(users.findByUsernameForUpdate("viewer")).thenReturn(Optional.of(user));
        when(passwords.matches("old-password", user.getPassword())).thenReturn(true);
        when(passwords.encode("replacement-password")).thenReturn("new-encoded-password");

        accounts.changePassword("viewer", new AccountService.PasswordChange("old-password", "replacement-password"));

        assertEquals("new-encoded-password", user.getPassword());
    }
}
