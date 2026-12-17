package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EventCorrectionService {

    private final BetRepository betRepository;
    private final EventRepository eventRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public void correctAndResettle(RealLifeEvent event, Map<Long, Long> winningOptionByMarket,
                                   String outcomeNote, Employee admin) {
        if (event == null || !event.isResolved() || event.getResolvedAt() == null) {
            throw new BettingException("dispute.error.event.unresolved");
        }
        event = eventRepository.lockById(event.getEventId())
                .filter(RealLifeEvent.class::isInstance)
                .map(RealLifeEvent.class::cast)
                .orElseThrow(() -> new BettingException("error.event.missing"));
        if (!event.isResolved() || event.getResolvedAt() == null) {
            throw new BettingException("dispute.error.event.unresolved");
        }
        if (admin == null || admin.getRole() != EmployeeRole.ADMIN) {
            throw new BettingException("error.admin.only");
        }
        String cleanNote = outcomeNote == null ? "" : outcomeNote.trim();
        if (cleanNote.isEmpty() || cleanNote.length() > Dispute.MAX_REASON_LENGTH) {
            throw new BettingException("dispute.error.outcome");
        }

        List<BettingMarket> markets = event.getMarkets();
        if (markets == null || markets.isEmpty() || winningOptionByMarket == null
                || winningOptionByMarket.size() != markets.size()) {
            throw new BettingException("dispute.error.outcome.markets");
        }
        Set<Long> marketIds = new HashSet<>();
        List<BetOption> winners = new ArrayList<>();
        for (BettingMarket market : markets) {
            Long marketId = market.getMarketId();
            Long optionId = winningOptionByMarket.get(marketId);
            if (marketId == null || !marketIds.add(marketId) || optionId == null || market.getOptions().isEmpty()) {
                throw new BettingException("dispute.error.outcome.markets");
            }
            BetOption winner = market.getOptions().stream()
                    .filter(option -> optionId.equals(option.getOptionId()))
                    .findFirst()
                    .orElseThrow(() -> new BettingException("dispute.error.outcome.option"));
            winners.add(winner);
        }
        for (int i = 0; i < markets.size(); i++) {
            BettingMarket market = markets.get(i);
            BetOption winner = winners.get(i);
            market.getOptions().forEach(option -> option.setResult(option == winner
                    ? OptionResult.WON : OptionResult.LOST));
            market.setStatus(MarketStatus.SETTLED);
        }

        LocalDateTime now = LocalDateTime.now();
        event.setResolvedBy(admin);
        event.setResolvedAt(now);
        event.setOutcomeNote(cleanNote);
        event.setStatus(EventStatus.FINISHED);

        for (Bet bet : betRepository.findByEvent(event)) {
            resettle(bet, now);
        }
    }

    private void resettle(Bet bet, LocalDateTime now) {
        if (bet.getStatus() == BetStatus.CASHED_OUT) {
            return;
        }

        boolean lost = false;
        boolean pending = false;
        boolean hasWonSelection = false;
        BigDecimal winningOdds = BigDecimal.ONE;
        for (BetSelection selection : bet.getSelections()) {
            OptionResult result = selection.getOption().getResult();
            if (result == OptionResult.LOST) {
                lost = true;
                break;
            }
            if (result == OptionResult.PENDING) {
                pending = true;
            } else if (result == OptionResult.WON) {
                hasWonSelection = true;
                winningOdds = winningOdds.multiply(selection.getOddsAtPlacement());
            }
        }

        BigDecimal payout = BigDecimal.ZERO;
        BigDecimal refund = BigDecimal.ZERO;
        if (lost) {
            bet.setStatus(BetStatus.LOST);
        } else if (pending) {
            bet.setStatus(BetStatus.OPEN);
        } else if (!hasWonSelection) {
            bet.setStatus(BetStatus.VOID);
            refund = bet.getStake();
        } else {
            bet.setStatus(BetStatus.WON);
            payout = bet.getStake().multiply(winningOdds).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal previousPayout = amountPreviouslyCredited(bet, TransactionType.BET_PAYOUT);
        BigDecimal previousRefund = amountPreviouslyCredited(bet, TransactionType.REFUND);
        BigDecimal payoutAdjustment = payout.subtract(previousPayout);
        BigDecimal refundAdjustment = refund.subtract(previousRefund);
        BigDecimal balanceAdjustment = payoutAdjustment.add(refundAdjustment);

        Customer customer = bet.getCustomer();
        BigDecimal newBalance = customer.getBalance().add(balanceAdjustment);
        if (newBalance.signum() < 0) {
            throw new BettingException("dispute.error.insufficient.balance", customer.getUsername());
        }
        customer.setBalance(newBalance);
        if (payoutAdjustment.signum() != 0) {
            transactionRepository.save(new Transaction(customer, bet, TransactionType.BET_PAYOUT,
                    payoutAdjustment, now));
        }
        if (refundAdjustment.signum() != 0) {
            transactionRepository.save(new Transaction(customer, bet, TransactionType.REFUND,
                    refundAdjustment, now));
        }
    }

    private BigDecimal amountPreviouslyCredited(Bet bet, TransactionType type) {
        BigDecimal amount = transactionRepository.sumAmountByBetAndType(bet, type);
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
