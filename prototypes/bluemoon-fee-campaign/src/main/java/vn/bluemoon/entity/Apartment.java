package vn.bluemoon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import java.math.BigDecimal;

/** Bản tối thiểu (chỉ đọc). Bảng đầy đủ thuộc dữ liệu nền của nhóm. */
@Entity @Table(name = "apartments") @Getter
public class Apartment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "apartment_code")
    private String apartmentCode;
    /** Diện tích (m²), dùng cho phí tính theo m². */
    @Column(name = "area")
    private BigDecimal area;
}
