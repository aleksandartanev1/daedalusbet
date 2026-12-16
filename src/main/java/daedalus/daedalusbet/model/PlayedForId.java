package daedalus.daedalusbet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayedForId implements Serializable {
    private Long player;
    private Long club;
    private LocalDate startDate;
}
