package daedalus.daedalusbet.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sports")
@NoArgsConstructor
public class Sport extends Topic {
    public Sport(String name) {
        super(name);
    }
}
