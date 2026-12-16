package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "competitions")
@Getter
@Setter
@NoArgsConstructor
public class Competition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long competitionId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type;

    private String country;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sport_id")
    private Sport sport;

    public Competition(String name, String type, String country, Sport sport) {
        this.name = name;
        this.type = type;
        this.country = country;
        this.sport = sport;
    }
}
