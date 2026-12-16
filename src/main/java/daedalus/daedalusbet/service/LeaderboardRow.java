package daedalus.daedalusbet.service;

import java.math.BigDecimal;

public record LeaderboardRow(String username, BigDecimal profit, Long bets, BigDecimal staked) {
}
