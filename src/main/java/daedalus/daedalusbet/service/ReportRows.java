package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.BetStatus;
import daedalus.daedalusbet.model.BettingMarket;
import daedalus.daedalusbet.model.Event;
import daedalus.daedalusbet.model.TransactionType;

import java.math.BigDecimal;

public final class ReportRows {

    private ReportRows() { }

    public record EventPopularity(Event event, long bets, BigDecimal staked) { }

    public record BetsByStatus(BetStatus status, long count, BigDecimal staked) { }

    public record TransactionsByType(TransactionType type, long count, BigDecimal amount) { }

    public record MarketResult(BettingMarket market, long selections, long won) { }
}
