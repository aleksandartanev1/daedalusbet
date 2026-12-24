package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetOptionRepository;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Заедничка пресметка на пазарите и отворените тикети при разрешување или откажување настан. */
@Service
@RequiredArgsConstructor
public class EventSettlementService {

    private final BetOptionRepository optionRepository;
    private final BetRepository betRepository;
    private final CustomerRepository customerRepository;
    private final EventCorrectionService correctionService;

    /** Ги заклучува исходите, за да не може паралелно да се постави облог, и ги враќа непресметаните пазари. */
    @Transactional
    public List<BettingMarket> lockUnsettledMarkets(Event event) {
        optionRepository.lockByEvent(event);
        return event.getMarkets().stream().filter(m -> m.getStatus() != MarketStatus.SETTLED).toList();
    }

    @Transactional
    public void settle(Event event, Map<Long, Long> winningOptionByMarket, LocalDateTime now) {
        List<BettingMarket> markets = lockUnsettledMarkets(event);
        List<BetOption> winners = new ArrayList<>();
        for (BettingMarket market : markets) {
            Long winnerId = winningOptionByMarket == null ? null : winningOptionByMarket.get(market.getMarketId());
            if (winnerId == null) {
                throw new BettingException("dispute.error.outcome.markets");
            }
            winners.add(market.getOptions().stream()
                    .filter(o -> winnerId.equals(o.getOptionId()) && o.getResult() == OptionResult.PENDING)
                    .findFirst()
                    .orElseThrow(() -> new BettingException("dispute.error.outcome.option")));
        }
        for (int i = 0; i < markets.size(); i++) {
            BetOption winner = winners.get(i);
            closeMarket(markets.get(i), option -> option == winner ? OptionResult.WON : OptionResult.LOST);
        }
        closeEvent(event, now);
    }

    @Transactional
    public void voidAll(Event event, LocalDateTime now) {
        List<BettingMarket> markets = lockUnsettledMarkets(event);
        boolean hasResult = event.getMarkets().stream()
                .flatMap(m -> m.getOptions().stream())
                .anyMatch(o -> o.getResult() == OptionResult.WON || o.getResult() == OptionResult.LOST);
        if (hasResult) {
            throw new BettingException("settlement.error.has.results");
        }
        markets.forEach(market -> closeMarket(market, option -> OptionResult.VOID));
        closeEvent(event, now);
    }

    private static void closeMarket(BettingMarket market,
                                    java.util.function.Function<BetOption, OptionResult> result) {
        market.getOptions().stream()
                .filter(o -> o.getResult() == OptionResult.PENDING)
                .forEach(o -> o.setResult(result.apply(o)));
        market.setStatus(MarketStatus.SETTLED);
    }

    private void closeEvent(Event event, LocalDateTime now) {
        if (event.getChatRoom() != null && event.getChatRoom().isOpen()) {
            event.getChatRoom().setStatus("closed");
        }
        // Клиентите се заклучуваат пред да се вчитаат тикетите, за салдото да биде најновото.
        List<Long> customerIds = betRepository.findCustomerIdsByEventAndStatus(event, BetStatus.OPEN);
        if (customerIds.isEmpty()) {
            return;
        }
        customerRepository.lockByIds(customerIds);
        for (Bet bet : betRepository.lockByEventAndStatus(event, BetStatus.OPEN)) {
            correctionService.resettle(bet, now);
        }
    }
}
