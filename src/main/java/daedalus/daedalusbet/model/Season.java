package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "seasons", uniqueConstraints = @UniqueConstraint(columnNames = {"competition_id", "name"}))
@Getter
@Setter
@NoArgsConstructor
public class Season {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long seasonId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @ManyToOne(optional = false)
    @JoinColumn(name = "competition_id")
    private Competition competition;

    @ManyToMany
    @JoinTable(name = "competes_in",
                joinColumns = @JoinColumn(name = "season_id"),
                inverseJoinColumns = @JoinColumn(name = "club_id"))
    private Set<Club> clubs = new HashSet<>();


    public Season(String name, LocalDate startDate, LocalDate endDate, Competition competition) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.competition = competition;
    }
}
