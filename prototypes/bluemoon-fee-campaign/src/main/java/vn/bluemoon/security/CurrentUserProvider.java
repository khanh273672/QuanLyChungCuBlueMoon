package vn.bluemoon.security;

import vn.bluemoon.entity.User;

/**
 * Trả về tài khoản quản trị đang đăng nhập.
 * Khi ghép vào backend chung: thay bean này bằng bản đọc từ SecurityContext
 * và kiểm tra role quản trị (ném UnauthorizedException / 403 nếu không đủ quyền).
 */
public interface CurrentUserProvider {
    User currentAdmin();
}
