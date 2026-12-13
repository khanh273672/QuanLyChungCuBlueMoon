package vn.bluemoon.entity;

/** Cách tính số tiền phải thu cho mỗi căn từ đơn giá. */
public enum PricingMethod {
    /** Mỗi căn trả đúng đơn giá (VD: 150.000đ/căn/tháng). */
    PER_APARTMENT,
    /** Đơn giá × diện tích từng căn (VD: 10.000đ/m² × 50 m² = 500.000đ). */
    PER_M2
}
