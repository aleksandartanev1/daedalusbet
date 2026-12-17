package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bets")
@Getter
@Setter
@NoArgsConstructor
public class Bet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long betId;

    @Column(nullable = false)
    private BetStatus status = BetStatus.OPEN;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal stake;

    @Column(nullable = false)
    private LocalDateTime timePlaced;

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @OneToMany(mappedBy = "bet", cascade = CascadeType.ALL)
    private List<BetSelection> selections = new ArrayList<>();

    public BigDecimal getTotalOdds() {
        return selections.stream()
                .map(BetSelection::getOddsAtPlacement)
                .reduce(BigDecimal.ONE, BigDecimal::multiply)
                .setScale(2, RoundingMode.HALF_UP);
    }
    public BigDecimal getPotentialPayout() {
        return selections.stream()
                .map(BetSelection::getOddsAtPlacement)
                .reduce(stake, BigDecimal::multiply)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
