package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "betting_markets")
@Getter
@Setter
@NoArgsConstructor
public class BettingMarket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long marketId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MarketStatus status = MarketStatus.OPEN;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id")
    private Event event;


    @ManyToOne(optional = false)
    @JoinColumn(name = "created_by")
    private Employee createdBy;


    @OneToMany(mappedBy = "market", cascade = CascadeType.ALL)
    @OrderBy("optionId")
    private List<BetOption> options = new ArrayList<>();

    public BettingMarket(String name, Event event, Employee createdBy) {
        this.name = name;
        this.event = event;
        this.createdBy = createdBy;
    }

    public boolean isBettable() {
        return status == MarketStatus.OPEN && event.acceptsBets(LocalDateTime.now());
    }

    public BetOption addOption(String name, String odds) {
        BetOption option = new BetOption(name, new java.math.BigDecimal(odds), this);
        options.add(option);
        return option;
    }
}