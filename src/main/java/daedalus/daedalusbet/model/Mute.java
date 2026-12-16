package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "mutes")
@Getter
@Setter
@NoArgsConstructor
public class Mute {

    public static final int MAX_REASON_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long muteId;

    @Column(nullable = false)
    private LocalDateTime startsAt;

    private LocalDateTime endsAt;

    @Column(nullable = false, length = MAX_REASON_LENGTH)
    private String reason;

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(optional = false)
    @JoinColumn(name = "issued_by")
    private Employee issuedBy;

    public Mute(Customer customer, Employee issuedBy, String reason, LocalDateTime startsAt, LocalDateTime endsAt) {
        this.customer = customer;
        this.issuedBy = issuedBy;
        this.reason = reason;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    public boolean isPermanent() {
        return endsAt == null;
    }

    public boolean isActive(LocalDateTime now) {
        return !now.isBefore(startsAt) && (endsAt == null || now.isBefore(endsAt));
    }
}
