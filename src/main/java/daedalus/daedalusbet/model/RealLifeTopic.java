package daedalus.daedalusbet.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "real_life_topics")
@NoArgsConstructor
public class RealLifeTopic extends Topic {
    public RealLifeTopic(String name) {
        super(name);
    }
}
