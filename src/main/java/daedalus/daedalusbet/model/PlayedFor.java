package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "played_for")
@IdClass(PlayedForId.class)
@Getter
@Setter
@NoArgsConstructor
public class PlayedFor {
    @Id
    @ManyToOne
    @JoinColumn(name = "player_id")
    private Player player;

    @Id
    @ManyToOne
    @JoinColumn(name = "club_id")
    private Club club;

    @Id
    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    public PlayedFor(Player player, Club club, LocalDate startDate) {
        this.player = player;
        this.club = club;
        this.startDate = startDate;
    }

    public boolean isCurrent() {
        return endDate == null;
    }


}
