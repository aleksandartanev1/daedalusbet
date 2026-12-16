package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "clubs")
@Getter
@Setter
@NoArgsConstructor
public class Club {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long clubId;

    @Column(nullable = false)
    private String name;

    private String stadium;

    private String logo;

    @Column(nullable = false)
    private String country;

    public Club(String name, String stadium, String logo, String country) {
        this.name = name;
        this.stadium = stadium;
        this.logo = logo;
        this.country = country;
    }
}
