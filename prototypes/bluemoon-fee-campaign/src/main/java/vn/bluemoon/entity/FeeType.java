package vn.bluemoon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity @Table(name = "fee_types") @Getter @Setter
public class FeeType {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private FeeCategory category;
    @Column(name = "unit_price")
    private BigDecimal unitPrice;
    @Column(name = "is_mandatory")
    private boolean mandatory;
    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_method")
    private PricingMethod pricingMethod = PricingMethod.PER_APARTMENT;
    private String description;
}
