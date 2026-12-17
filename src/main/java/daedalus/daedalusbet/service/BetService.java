package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import daedalus.daedalusbet.web.forms.BetForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BetService {

    private final EventRepository eventRepository;
    private final BetOptionRepository optionRepository;
    private final CustomerRepository customerRepository;
    private final BetRepository betRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<Event> events() {
        return eventRepository.findAll().stream()
                .sorted(Comparator.comparing((Event event) -> !isOpen(event))
                        .thenComparing(Event::getStartTimeDate))
                .toList();
    }

    @Transactional
    public Bet placeBet(BetForm form, String username) {
        BigDecimal stake = form.getStake();
        if (stake == null || stake.signum() <= 0 || stake.stripTrailingZeros().scale() > 2) {
            throw new BettingException("bet.error.stake");
        }

        List<BetOption> options = lockOptions(form.getOptionIds());
        Customer customer = customerRepository.findByUsername(username)
                .orElseThrow(() -> new BettingException("error.customers.only"));
        checkFunds(customer, stake);

        LocalDateTime now = LocalDateTime.now();
        Bet bet = new Bet();
        bet.setCustomer(customer);
        bet.setStake(stake);
        bet.setTimePlaced(now);
        options.forEach(option -> bet.getSelections().add(new BetSelection(bet, option)));
        betRepository.save(bet);

        transactionRepository.save(new Transaction(customer, bet, TransactionType.BET_STAKE, stake, now));
        customer.setBalance(customer.getBalance().subtract(stake));
        return bet;
    }

    @Transactional(readOnly = true)
    public List<Bet> bets(Customer customer) {
        return betRepository.findByCustomerOrderByTimePlacedDesc(customer);
    }

    @Transactional(readOnly = true)
    public List<Transaction> transactions(Customer customer) {
        return transactionRepository.findByCustomerOrderByTimestampDesc(customer);
    }

    private static boolean isOpen(Event event) {
        return event.getMarkets().stream().anyMatch(BettingMarket::isBettable);
    }

    private List<BetOption> lockOptions(List<Long> optionIds) {
        if (optionIds == null || optionIds.isEmpty()) {
            throw new BettingException("bet.error.options");
        }
        List<BetOption> options = optionRepository.findByOptionIdInOrderByOptionId(optionIds);
        if (options.size() != optionIds.size()
                || options.stream().anyMatch(option -> !option.getMarket().isBettable())) {
            throw new BettingException("bet.error.closed");
        }
        Set<Long> events = new HashSet<>();
        for (BetOption option : options) {
            if (!events.add(option.getMarket().getEvent().getEventId())) {
                throw new BettingException("bet.error.same.event");
            }
        }
        return options;
    }

    private void checkFunds(Customer customer, BigDecimal stake) {
        if (customer.getBalance().compareTo(stake) < 0) {
            throw new BettingException("bet.error.balance");
        }
        BigDecimal stakedToday = transactionRepository.sumAmount(
                customer, TransactionType.BET_STAKE, LocalDate.now().atStartOfDay());
        if (customer.getDailyLimit() != null
                && stakedToday.add(stake).compareTo(customer.getDailyLimit()) > 0) {
            throw new BettingException("bet.error.limit");
        }
    }
}
