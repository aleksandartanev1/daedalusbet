package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "players")
@Getter @Setter
@NoArgsConstructor
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long playerId;

    @Column(nullable = false, length = 60)
    private String firstName;
    @Column(nullable = false, length = 60)
    private String lastName;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, length = 60)
    private String nationality;

    @ElementCollection
    @CollectionTable(name = "player_positions",
    joinColumns = @JoinColumn(name = "player_id"))
    @Column(name = "position", length = 30)
    @Enumerated(EnumType.STRING)
    private Set<Position> positions = EnumSet.noneOf(Position.class);

    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDate desc")
    private List<PlayedFor> memberships = new ArrayList<>();

    public Player(String firstName, String lastName, LocalDate dateOfBirth, String nationality) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.nationality = nationality;
    }

    public String getFirstName() {
        return firstName + " " +  lastName;
    }

    public Club getCurrentClub() {
        return memberships.stream()
                .filter(PlayedFor::isCurrent)
                .map(PlayedFor::getClub)
                .findFirst()
                .orElse(null);
    }
}
