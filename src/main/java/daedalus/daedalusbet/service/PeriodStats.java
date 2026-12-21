package daedalus.daedalusbet.service;

import java.math.BigDecimal;
import java.util.List;

public record PeriodStats(long tickets, long won, long lost, long open, long voided, long cashedOut,
                          BigDecimal totalStake, BigDecimal successPercent,
                          List<ReportRows.TransactionsByType> transactions) {
}
