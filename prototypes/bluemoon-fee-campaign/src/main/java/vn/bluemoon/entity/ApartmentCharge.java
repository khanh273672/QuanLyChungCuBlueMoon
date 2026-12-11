package vn.bluemoon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "apartment_charges",
       uniqueConstraints = @UniqueConstraint(columnNames = {"campaign_id", "apartment_id"}))
@Getter @Setter
public class ApartmentCharge {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id")
    private FeeCampaign campaign;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;
    @Column(name = "amount_due")
    private BigDecimal amountDue;
    @Column(name = "due_date")
    private LocalDate dueDate;
}
