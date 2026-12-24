package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MatchResultService {

    private static final int MAX_GOALS = 99;

    private final EventRepository eventRepository;
    private final BetRepository betRepository;
    private final EventSettlementService settlementService;

    /** Пазари чиј исход не може да се пресмета од резултатот, па го избира известувачот. */
    @Transactional(readOnly = true)
    public List<BettingMarket> manualMarkets(Match match) {
        return match.getMarkets().stream()
                .filter(m -> m.getStatus() != MarketStatus.SETTLED && MarketType.forMatchMarket(m).isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Bet> bets(Match match) {
        return betRepository.findByEvent(match);
    }

    @Transactional
    public void finish(Long matchId, Integer homeScore, Integer awayScore, Map<Long, Long> chosenWinners,
                       Employee reporter) {
        requireEventReporter(reporter);
        Match match = lock(matchId);
        if (!match.isFinishable()) {
            throw new BettingException("result.error.status");
        }
        if (!validScore(homeScore) || !validScore(awayScore)) {
            throw new BettingException("live.error.score");
        }

        Map<Long, Long> winners = new HashMap<>();
        for (BettingMarket market : settlementService.lockUnsettledMarkets(match)) {
            Long winner = MarketType.forMatchMarket(market)
                    .map(type -> optionId(market, type.winningOption(homeScore, awayScore)))
                    .orElseGet(() -> chosenWinners == null ? null : chosenWinners.get(market.getMarketId()));
            winners.put(market.getMarketId(), winner);
        }
        settlementService.settle(match, winners, LocalDateTime.now());
        match.setHomeScore(homeScore);
        match.setAwayScore(awayScore);
        match.setStatus(EventStatus.FINISHED);
    }

    @Transactional
    public void cancel(Long matchId, Employee reporter) {
        requireEventReporter(reporter);
        Match match = lock(matchId);
        if (!match.isCancellable()) {
            throw new BettingException("result.error.cancel.status");
        }
        settlementService.voidAll(match, LocalDateTime.now());
        match.setStatus(EventStatus.CANCELLED);
    }

    private static Long optionId(BettingMarket market, String optionName) {
        return market.getOptions().stream()
                .filter(o -> o.getName().equals(optionName))
                .map(BetOption::getOptionId)
                .findFirst()
                .orElseThrow(() -> new BettingException("dispute.error.outcome.option"));
    }

    private static boolean validScore(Integer score) {
        return score != null && score >= 0 && score <= MAX_GOALS;
    }

    private Match lock(Long matchId) {
        return eventRepository.lockById(matchId)
                .filter(Match.class::isInstance)
                .map(Match.class::cast)
                .orElseThrow(() -> new BettingException("error.not.match"));
    }

    private static void requireEventReporter(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.EVENT_REPORTER) {
            throw new BettingException("error.event.reporter.only");
        }
    }
}
