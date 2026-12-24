package daedalus.daedalusbet.web.forms;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class ResolveEventForm {
    private Map<Long, Long> winners = new HashMap<>();
    private String outcomeNote;
    private boolean sourceConfirmed;
}
