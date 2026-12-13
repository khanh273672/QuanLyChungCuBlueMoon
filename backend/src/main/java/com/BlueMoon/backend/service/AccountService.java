package com.BlueMoon.backend.service;

import com.BlueMoon.backend.model.User;
import com.BlueMoon.backend.repository.UserRepository;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class AccountService {
    private static final int BCRYPT_MAX_BYTES = 72;
    private final UserRepository users;
    private final PasswordEncoder passwords;

    public AccountService(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public Profile profile(String username) {
        return Profile.from(activeUser(username, false));
    }

    @Transactional
    public Profile update(String username, ProfileUpdate request) {
        User user = activeUser(username, true);
        String email = request.email().strip();
        String phone = request.phone().strip();
        if (!email.equals(user.getEmail())) {
            verifyCurrentPassword(user, request.currentPassword());
            if (users.existsByEmailAndIdNot(email, user.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email đã được sử dụng.");
            }
        }
        if (!phone.equals(user.getPhone().strip())) {
            if (!phone.matches("\\+?[0-9]{8,15}")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số điện thoại phải có từ 8 đến 15 chữ số.");
            }
            if (users.existsByPhoneAndIdNot(phone, user.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng.");
            }
            user.setPhone(phone);
        }
        user.setFullName(request.fullName().strip());
        user.setEmail(email);
        try {
            return Profile.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email hoặc số điện thoại đã được sử dụng.", error);
        }
    }

    @Transactional
    public void changePassword(String username, PasswordChange request) {
        String replacement = request.newPassword();
        if (exceedsPasswordLimit(replacement)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải dài tối đa 72 byte.");
        }
        User user = activeUser(username, true);
        verifyCurrentPassword(user, request.currentPassword());
        if (passwords.matches(replacement, user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        user.setPassword(passwords.encode(replacement));
    }

    private void verifyCurrentPassword(User user, String password) {
        if (password == null || password.isBlank() || exceedsPasswordLimit(password)
                || !passwords.matches(password, user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không chính xác.");
        }
    }

    private static boolean exceedsPasswordLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }

    private User activeUser(String username, boolean lock) {
        var user = lock ? users.findByUsernameForUpdate(username) : users.findByUsername(username);
        return user.filter(account -> "ACTIVE".equals(account.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tài khoản chưa hoạt động."));
    }

    public record Profile(String username, String fullName, String email, String phone, String role) {
        private static Profile from(User user) {
            return new Profile(user.getUsername(), user.getFullName(), user.getEmail(), user.getPhone(), user.getRole());
        }
    }

    public record ProfileUpdate(@NotBlank @Size(max = 150) String fullName,
                                @NotBlank @Email @Size(max = 254) String email,
                                @NotBlank @Size(max = 32) String phone,
                                @Size(max = 256) String currentPassword) {}

    public record PasswordChange(@NotBlank @Size(max = 256) String currentPassword,
                                 @NotBlank @Size(min = 8, max = 72) String newPassword) {}
}
