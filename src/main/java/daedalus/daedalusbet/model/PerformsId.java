package daedalus.daedalusbet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PerformsId implements Serializable {
    private Long match;
    private Long player;
}
