package daedalus.daedalusbet.web.forms;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class BetForm {
    private List<Long> optionIds = new ArrayList<>();
    private BigDecimal stake;
}
