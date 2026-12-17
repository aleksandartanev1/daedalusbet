package daedalus.daedalusbet.web.forms;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class DisputeForm {

    private Map<Long, Long> winners = new HashMap<>();

    private String outcomeNote;
}
