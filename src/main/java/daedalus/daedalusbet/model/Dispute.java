package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "disputes")
@Getter
@Setter
@NoArgsConstructor
public class Dispute {

    public static final int MAX_REASON_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long disputeId;

    @Column(nullable = false, length = MAX_REASON_LENGTH)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DisputeStatus status = DisputeStatus.OPEN;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime reviewedAt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "raised_by")
    private Customer raisedBy;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id")
    private RealLifeEvent event;

    @ManyToOne
    @JoinColumn(name = "reviewed_by")
    private Employee reviewedBy;

    public Dispute(Customer raisedBy, RealLifeEvent event, String reason, LocalDateTime createdAt) {
        this.raisedBy = raisedBy;
        this.event = event;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public boolean isOpen() {
        return status == DisputeStatus.OPEN;
    }

    public void review(DisputeStatus decision, Employee admin, LocalDateTime when) {
        this.status = decision;
        this.reviewedBy = admin;
        this.reviewedAt = when;
    }
}
