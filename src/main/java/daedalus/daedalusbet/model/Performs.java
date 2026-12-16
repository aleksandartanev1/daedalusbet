package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "performs")
@IdClass(PerformsId.class)
@Getter
@Setter
@NoArgsConstructor
public class Performs {

    public static final int MAX_MINUTES = 130;
    public static final int MAX_YELLOW = 2;

    @Id
    @ManyToOne
    @JoinColumn(name = "match_id")
    private Match match;

    @Id
    @ManyToOne
    @JoinColumn(name = "player_id")
    private Player player;

    @ManyToOne(optional = false)
    @JoinColumn(name = "club_id")
    private Club club;

    @Column(nullable = false)
    private boolean started;

    @Column(nullable = false)
    private int minutes;

    @Column(name = "yellow_cards", nullable = false)
    private int yellowCards;

    @Column(name = "red_card", nullable = false)
    private boolean redCard;

    @Column(nullable = false)
    private int goals;

    @Column(nullable = false)
    private int assists;

    public Performs(Match match, Player player, Club club) {
        this.match = match;
        this.player = player;
        this.club = club;
    }
}