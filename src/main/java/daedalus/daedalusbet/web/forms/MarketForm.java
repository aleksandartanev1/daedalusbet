package daedalus.daedalusbet.web.forms;

import daedalus.daedalusbet.model.MarketType;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class MarketForm {
    private Long eventId;
    private MarketType type;
    private String description;
    private List<BigDecimal> odds = new ArrayList<>();
}
