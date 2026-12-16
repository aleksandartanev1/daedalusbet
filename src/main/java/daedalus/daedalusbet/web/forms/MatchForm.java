package daedalus.daedalusbet.web.forms;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class MatchForm {
    private Long seasonId;
    private Long homeClubId;
    private Long awayClubId;
    private String round;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startTime;
}
