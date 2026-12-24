package daedalus.daedalusbet.web.forms;

import lombok.Data;

@Data
public class PlayerStatsForm {
    private boolean started;
    private Integer minutes = 0;
    private Integer goals = 0;
    private Integer assists = 0;
    private Integer yellowCards = 0;
    private boolean redCard;
}
