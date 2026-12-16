package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "bet_selections")
@Getter
@Setter
@NoArgsConstructor
public class BetSelection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long selectionId;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal oddsAtPlacement;

    @ManyToOne(optional = false)
    @JoinColumn(name = "bet_id")
    private Bet bet;

    @ManyToOne(optional = false)
    @JoinColumn(name = "option_id")
    private BetOption option;

    public BetSelection(Bet bet, BetOption option) {
        this.bet = bet;
        this.option = option;
        this.oddsAtPlacement = option.getOdds();
    }
}
