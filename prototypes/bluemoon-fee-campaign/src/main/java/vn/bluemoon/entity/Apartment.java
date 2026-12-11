package vn.bluemoon.entity;

import jakarta.persistence.*;
import lombok.Getter;

/** Bản tối thiểu (chỉ đọc). Bảng đầy đủ thuộc dữ liệu nền của nhóm. */
@Entity @Table(name = "apartments") @Getter
public class Apartment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "apartment_code")
    private String apartmentCode;
}
