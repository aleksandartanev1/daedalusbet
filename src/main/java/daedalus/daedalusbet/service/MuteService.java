package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.CustomerRepository;
import daedalus.daedalusbet.repository.MuteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MuteService {

    private final MuteRepository muteRepository;
    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public List<Mute> active() {
        return muteRepository.findActive(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<Customer> customers() {
        return customerRepository.findAll().stream().sorted(Comparator.comparing(Customer::getUsername)).toList();
    }

    @Transactional(readOnly = true)
    public List<Mute> history(Customer customer) {
        return muteRepository.findByCustomerOrderByStartsAtDesc(customer);
    }

    @Transactional
    public Mute mute(Long customerId, MuteDuration duration, String reason, Employee moderator) {
        requireModerator(moderator);
        // Клиентот се заклучува за двајца модератори да не издадат ограничување истовремено.
        Customer customer = customerId == null ? null
                : customerRepository.lockByIds(List.of(customerId)).stream().findFirst().orElse(null);
        if (customer == null) {
            throw new BettingException("mute.error.customer");
        }
        if (duration == null) {
            throw new BettingException("mute.error.duration");
        }
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty() || cleanReason.length() > Mute.MAX_REASON_LENGTH) {
            throw new BettingException("mute.error.reason");
        }
        LocalDateTime now = LocalDateTime.now();
        if (muteRepository.activeFor(customer, now).isPresent()) {
            throw new BettingException("mute.error.already.active");
        }
        return muteRepository.save(new Mute(customer, moderator, cleanReason, now, duration.endsAt(now)));
    }

    /** Го завршува ограничувањето без да го избрише. Враќа true ако клиентот има друго активно ограничување. */
    @Transactional
    public boolean lift(Long muteId, Employee moderator) {
        requireModerator(moderator);
        Mute mute = muteRepository.lockById(muteId).orElseThrow(() -> new BettingException("mute.error.missing"));
        LocalDateTime now = LocalDateTime.now();
        if (!mute.isActive(now) || !mute.getStartsAt().isBefore(now)) {
            throw new BettingException("mute.error.not.active");
        }
        mute.setEndsAt(now);
        return muteRepository.findActiveFor(mute.getCustomer(), now).stream().anyMatch(other -> other != mute);
    }

    private static void requireModerator(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.MODERATOR) {
            throw new BettingException("mute.error.moderator.only");
        }
    }
}
