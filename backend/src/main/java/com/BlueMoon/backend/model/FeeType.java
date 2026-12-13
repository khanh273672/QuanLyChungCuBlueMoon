package com.BlueMoon.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "fee_types")
public class FeeType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeeCategory category;

    @Column(name = "unit_price", precision = 18, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "is_mandatory", nullable = false)
    private Boolean isMandatory;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_method", nullable = false)
    private PricingMethod pricingMethod = PricingMethod.PER_APARTMENT;

    @Column(nullable = false, length = 500)
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public FeeCategory getCategory() { return category; }
    public void setCategory(FeeCategory category) { this.category = category; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public Boolean getIsMandatory() { return isMandatory; }
    public void setIsMandatory(Boolean isMandatory) { this.isMandatory = isMandatory; }

    public PricingMethod getPricingMethod() { return pricingMethod; }
    public void setPricingMethod(PricingMethod pricingMethod) { this.pricingMethod = pricingMethod; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
