package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "bet_options")
@Getter
@Setter
@NoArgsConstructor
public class BetOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long optionId;

    @Column(nullable = false)
    private String name;


    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal odds;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OptionResult result = OptionResult.PENDING;

    @ManyToOne(optional = false)
    @JoinColumn(name = "market_id")
    private BettingMarket market;

    public BetOption(String name, BigDecimal odds, BettingMarket market) {
        this.name = name;
        this.odds = odds;
        this.market = market;
    }


    public int getImpliedPercent() {
        return (int) Math.round(100.0 / odds.doubleValue());
    }
}
