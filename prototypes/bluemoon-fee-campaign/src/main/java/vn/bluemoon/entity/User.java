package vn.bluemoon.entity;

import jakarta.persistence.*;
import lombok.Getter;

/** Bản tối thiểu (chỉ đọc). Bảng đầy đủ thuộc luồng 1 - Đăng ký tài khoản. */
@Entity @Table(name = "users") @Getter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    @Column(name = "full_name")
    private String fullName;
}
