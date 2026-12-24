package daedalus.daedalusbet.web.forms;

import daedalus.daedalusbet.model.MuteDuration;
import lombok.Data;

@Data
public class MuteForm {
    private Long customerId;
    private MuteDuration duration;
    private String reason;
    /** Собата од која е избран клиентот, за враќање назад; null ако не е избран од разговор. */
    private Long roomId;
}
