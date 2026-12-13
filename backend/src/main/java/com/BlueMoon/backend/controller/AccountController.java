package com.BlueMoon.backend.controller;

import com.BlueMoon.backend.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private final AccountService accounts;
    private final LogoutHandler logout;

    public AccountController(AccountService accounts, LogoutHandler accountLogoutHandler) {
        this.accounts = accounts;
        this.logout = accountLogoutHandler;
    }

    @GetMapping
    public ResponseEntity<AccountService.Profile> profile(Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(accounts.profile(principal.getName()));
    }

    @PutMapping
    public ResponseEntity<AccountService.Profile> update(@Valid @RequestBody AccountService.ProfileUpdate update,
                                                         Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(accounts.update(principal.getName(), update));
    }

    @PutMapping("/password")
    public Map<String, String> changePassword(@Valid @RequestBody AccountService.PasswordChange change,
                                               Authentication authentication, HttpServletRequest request,
                                               HttpServletResponse response) {
        accounts.changePassword(authentication.getName(), change);
        logout.logout(request, response, authentication);
        return Map.of("message", "Đã đổi mật khẩu. Vui lòng đăng nhập lại.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> accountError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }
}
