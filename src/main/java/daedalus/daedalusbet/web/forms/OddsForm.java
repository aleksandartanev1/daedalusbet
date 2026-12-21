package daedalus.daedalusbet.web.forms;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class OddsForm {

    private Map<Long, BigDecimal> odds = new HashMap<>();
}
