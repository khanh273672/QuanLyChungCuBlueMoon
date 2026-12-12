package vn.bluemoon.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.bluemoon.entity.User;
import vn.bluemoon.exception.UnauthorizedException;
import vn.bluemoon.repository.UserRepository;

/**
 * CHỈ DÙNG CHO PROTOTYPE chạy độc lập: đọc username từ header X-Username.
 * Không phải cơ chế xác thực thật; bỏ đi khi dùng đăng nhập của nhóm.
 */
@Component
@RequiredArgsConstructor
public class HeaderCurrentUserProvider implements CurrentUserProvider {
    private final HttpServletRequest request;
    private final UserRepository userRepo;

    @Override
    public User currentAdmin() {
        String username = request.getHeader("X-Username");
        if (username == null || username.isBlank()) {
            throw new UnauthorizedException("Chưa đăng nhập");
        }
        return userRepo.findByUsername(username.trim())
                .orElseThrow(() -> new UnauthorizedException("Tài khoản không tồn tại"));
    }
}
