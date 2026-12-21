package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetOptionRepository;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.BettingMarketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MarketManagementService {

    private static final BigDecimal MIN_ODDS = new BigDecimal("1.01");

    private final BettingMarketRepository marketRepository;
    private final BetOptionRepository optionRepository;
    private final BetRepository betRepository;
    private final EventCorrectionService correctionService;

    @Transactional(readOnly = true)
    public List<BettingMarket> manageableMarkets() {
        return marketRepository.findAll().stream()
                .filter(m -> m.getStatus() != MarketStatus.SETTLED)
                .sorted(Comparator.comparing((BettingMarket m) -> m.getEvent().getStartTimeDate())
                        .thenComparing(BettingMarket::getMarketId))
                .toList();
    }

    @Transactional(readOnly = true)
    public BettingMarket market(Long id) {
        return findMarket(id);
    }

    @Transactional(readOnly = true)
    public List<Bet> affectedBets(Long marketId) {
        return betRepository.findByMarket(findMarket(marketId));
    }

    @Transactional
    public void updateOdds(Long marketId, Map<Long, BigDecimal> newOdds, Employee manager) {
        requireOddsManager(manager);
        BettingMarket market = lockedMarket(marketId);
        if (market.getStatus() == MarketStatus.SETTLED) {
            throw new BettingException("market.error.settled");
        }
        for (BetOption option : market.getOptions()) {
            BigDecimal value = newOdds == null ? null : newOdds.get(option.getOptionId());
            if (value == null || value.compareTo(MIN_ODDS) < 0 || value.stripTrailingZeros().scale() > 2) {
                throw new BettingException("error.odds.min");
            }
        }
        for (BetOption option : market.getOptions()) {
            option.setOdds(newOdds.get(option.getOptionId()).setScale(2, RoundingMode.UNNECESSARY));
        }
    }

    @Transactional
    public void suspend(Long marketId, Employee manager) {
        requireOddsManager(manager);
        BettingMarket market = lockedMarket(marketId);
        if (market.getStatus() != MarketStatus.OPEN) {
            throw new BettingException("market.error.not.open");
        }
        market.setStatus(MarketStatus.SUSPENDED);
    }

    @Transactional
    public void reopen(Long marketId, Employee manager) {
        requireOddsManager(manager);
        BettingMarket market = lockedMarket(marketId);
        if (market.getStatus() != MarketStatus.SUSPENDED) {
            throw new BettingException("market.error.not.suspended");
        }
        boolean hasResult = market.getOptions().stream().anyMatch(o -> o.getResult() != OptionResult.PENDING);
        if (hasResult || !eventStillTakesBets(market.getEvent())) {
            throw new BettingException("market.error.event.closed");
        }
        market.setStatus(MarketStatus.OPEN);
    }

    @Transactional
    public int voidMarket(Long marketId, Employee manager) {
        requireOddsManager(manager);
        BettingMarket market = lockedMarket(marketId);
        if (market.getStatus() == MarketStatus.SETTLED) {
            throw new BettingException("market.error.settled");
        }
        market.getOptions().forEach(option -> option.setResult(OptionResult.VOID));
        market.setStatus(MarketStatus.SETTLED);

        LocalDateTime now = LocalDateTime.now();
        List<Bet> bets = betRepository.findByMarket(market);
        for (Bet bet : bets) {
            correctionService.resettle(bet, now);
        }
        return bets.size();
    }

    private static boolean eventStillTakesBets(Event event) {
        LocalDateTime now = LocalDateTime.now();
        return event.acceptsBets(now)
                || (event instanceof RealLifeEvent r
                && event.getStatus() == EventStatus.SCHEDULED
                && now.isBefore(r.getStartTimeDate()));
    }

    private BettingMarket findMarket(Long id) {
        return marketRepository.findById(id).orElseThrow(() -> new BettingException("error.market.missing"));
    }

    private BettingMarket lockedMarket(Long id) {
        BettingMarket market = findMarket(id);
        List<Long> optionIds = market.getOptions().stream().map(BetOption::getOptionId).toList();
        if (!optionIds.isEmpty()) {
            optionRepository.findByOptionIdInOrderByOptionId(optionIds);
        }
        return market;
    }

    private static void requireOddsManager(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.ODDS_MANAGER) {
            throw new BettingException("error.odds.manager.only");
        }
    }
}
