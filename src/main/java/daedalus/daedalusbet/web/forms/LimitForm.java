package daedalus.daedalusbet.web.forms;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class LimitForm {
    private BigDecimal dailyLimit;
}
