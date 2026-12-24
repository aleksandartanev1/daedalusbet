package daedalus.daedalusbet.web.forms;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class FinalResultForm {
    private Integer homeScore;
    private Integer awayScore;
    private Map<Long, Long> winners = new HashMap<>();
}
