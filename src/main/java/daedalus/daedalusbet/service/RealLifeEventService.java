package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.RealLifeEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RealLifeEventService {

    public static final int MAX_NOTE_LENGTH = 1000;
    public static final int MAX_REASON_LENGTH = 500;

    private static final List<EventStatus> UNRESOLVED =
            List.of(EventStatus.SCHEDULED, EventStatus.LIVE, EventStatus.POSTPONED);

    private final RealLifeEventRepository realLifeEventRepository;
    private final EventRepository eventRepository;
    private final BetRepository betRepository;
    private final EventSettlementService settlementService;

    @Transactional(readOnly = true)
    public List<RealLifeEvent> unresolved(boolean overdueOnly) {
        return overdueOnly
                ? realLifeEventRepository
                .findByResolvedAtIsNullAndStatusInAndResolutionDeadlineBeforeOrderByResolutionDeadline(
                        UNRESOLVED, LocalDateTime.now())
                : realLifeEventRepository.findByResolvedAtIsNullAndStatusInOrderByResolutionDeadline(UNRESOLVED);
    }

    @Transactional(readOnly = true)
    public Optional<RealLifeEvent> find(Long eventId) {
        return realLifeEventRepository.findById(eventId);
    }

    @Transactional(readOnly = true)
    public List<Bet> bets(RealLifeEvent event) {
        return betRepository.findByEvent(event);
    }

    public boolean isUnresolved(RealLifeEvent event) {
        return event.getResolvedAt() == null && UNRESOLVED.contains(event.getStatus());
    }

    public boolean isResolvable(RealLifeEvent event, LocalDateTime now) {
        return isUnresolved(event) && !now.isBefore(event.getClosesAt())
                && !now.isAfter(event.getResolutionDeadline());
    }

    @Transactional
    public void resolve(Long eventId, Map<Long, Long> winningOptionByMarket, String outcomeNote,
                        boolean sourceConfirmed, Employee reporter) {
        requireEventReporter(reporter);
        RealLifeEvent event = lockUnresolved(eventId);
        LocalDateTime now = LocalDateTime.now();
        if (!isResolvable(event, now)) {
            throw new BettingException("event.error.resolve.period");
        }
        if (!sourceConfirmed) {
            throw new BettingException("event.error.source");
        }
        String note = required(outcomeNote, MAX_NOTE_LENGTH, "dispute.error.outcome");

        settlementService.settle(event, winningOptionByMarket, now);
        event.setStatus(EventStatus.FINISHED);
        event.setResolvedBy(reporter);
        event.setResolvedAt(now);
        event.setOutcomeNote(note);
    }

    @Transactional
    public void cancel(Long eventId, String reason, Employee reporter) {
        requireEventReporter(reporter);
        RealLifeEvent event = lockUnresolved(eventId);
        String cleanReason = required(reason, MAX_REASON_LENGTH, "event.error.reason");

        settlementService.voidAll(event, LocalDateTime.now());
        event.setStatus(EventStatus.CANCELLED);
        String note = "Настанот е откажан. Причина: " + cleanReason;
        event.setDescription(event.getDescription() == null ? note : event.getDescription() + " " + note);
    }

    private RealLifeEvent lockUnresolved(Long eventId) {
        RealLifeEvent event = eventRepository.lockById(eventId)
                .filter(RealLifeEvent.class::isInstance)
                .map(RealLifeEvent.class::cast)
                .orElseThrow(() -> new BettingException("error.event.missing"));
        if (!isUnresolved(event)) {
            throw new BettingException("event.error.already.closed");
        }
        return event;
    }

    private static String required(String value, int max, String error) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty() || clean.length() > max) {
            throw new BettingException(error);
        }
        return clean;
    }

    private static void requireEventReporter(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.EVENT_REPORTER) {
            throw new BettingException("error.event.reporter.only");
        }
    }
}
