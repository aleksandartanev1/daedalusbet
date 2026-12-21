package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DisputeService {

    private final DisputeRepository disputeRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final EventRepository eventRepository;
    private final RealLifeEventRepository realLifeEventRepository;
    private final BetRepository betRepository;
    private final CurrentUserService currentUserService;
    private final EventCorrectionService eventCorrectionService;

    @Transactional
    public Dispute raise(Long eventId, String reason) {
        Customer actor = currentUserService.requireCustomer();
        Customer customer = customerRepository.findById(actor.getUserId())
                .orElseThrow(() -> new BettingException("error.customers.only"));
        String cleanReason = required(reason, Dispute.MAX_REASON_LENGTH, "dispute.error.reason");
        RealLifeEvent event = eventRepository.findById(eventId == null ? -1 : eventId)
                .filter(RealLifeEvent.class::isInstance)
                .map(RealLifeEvent.class::cast)
                .orElseThrow(() -> new BettingException("error.event.missing"));
        if (!isDisputable(event)) {
            throw new BettingException("dispute.error.event.unresolved");
        }
        if (disputeRepository.existsByEventAndRaisedByAndStatus(event, customer, DisputeStatus.OPEN)) {
            throw new BettingException("dispute.error.already.open");
        }
        return disputeRepository.save(new Dispute(customer, event, cleanReason, LocalDateTime.now()));
    }

    @Transactional(readOnly = true)
    public List<RealLifeEvent> disputableEvents() {
        return realLifeEventRepository.findByResolvedAtIsNotNullAndStatusOrderByResolvedAtDesc(EventStatus.FINISHED);
    }

    @Transactional(readOnly = true)
    public List<Dispute> myDisputes() {
        return disputeRepository.findByRaisedByOrderByCreatedAtDesc(currentUserService.requireCustomer());
    }

    @Transactional(readOnly = true)
    public Dispute myDispute(Long disputeId) {
        return disputeRepository.findByDisputeIdAndRaisedBy(disputeId, currentUserService.requireCustomer())
                .orElseThrow(() -> new BettingException("dispute.error.missing"));
    }

    private static boolean isDisputable(RealLifeEvent event) {
        return event.isResolved() && event.getResolvedAt() != null && event.getStatus() == EventStatus.FINISHED;
    }

    @Transactional(readOnly = true)
    public List<Dispute> openDisputes() {
        requireAdmin();
        return disputeRepository.findByStatusOrderByCreatedAt(DisputeStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public Dispute dispute(Long disputeId) {
        requireAdmin();
        return disputeRepository.findById(disputeId)
                .orElseThrow(() -> new BettingException("dispute.error.missing"));
    }

    @Transactional(readOnly = true)
    public List<Bet> relatedBets(Dispute dispute) {
        requireAdmin();
        return betRepository.findByEvent(dispute.getEvent());
    }

    @Transactional
    public Dispute reject(Long disputeId) {
        Employee admin = requireAdmin();
        Dispute dispute = openDispute(disputeId);
        dispute.review(DisputeStatus.REJECTED, admin, LocalDateTime.now());
        return disputeRepository.save(dispute);
    }

    @Transactional
    public Dispute accept(Long disputeId, Map<Long, Long> winningOptionByMarket, String outcomeNote) {
        Employee admin = requireAdmin();
        Dispute dispute = openDispute(disputeId);
        String cleanNote = required(outcomeNote, Dispute.MAX_REASON_LENGTH, "dispute.error.outcome");
        eventCorrectionService.correctAndResettle(dispute.getEvent(), winningOptionByMarket, cleanNote, admin);
        dispute.review(DisputeStatus.ACCEPTED, admin, LocalDateTime.now());
        return disputeRepository.save(dispute);
    }

    private Dispute openDispute(Long disputeId) {
        Dispute dispute = disputeRepository.lockById(disputeId == null ? -1 : disputeId)
                .orElseThrow(() -> new BettingException("dispute.error.missing"));
        if (!dispute.isOpen()) {
            throw new BettingException("dispute.error.closed");
        }
        required(dispute.getReason(), Dispute.MAX_REASON_LENGTH, "dispute.error.reason");
        return dispute;
    }

    private Employee requireAdmin() {
        Employee actor = currentUserService.requireEmployee();
        Employee admin = employeeRepository.findById(actor.getUserId())
                .orElseThrow(() -> new BettingException("error.employees.only"));
        if (admin.getRole() != EmployeeRole.ADMIN) {
            throw new BettingException("error.admin.only");
        }
        return admin;
    }

    private static String required(String value, int maxLength, String errorKey) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty() || clean.length() > maxLength) {
            throw new BettingException(errorKey, String.valueOf(maxLength));
        }
        return clean;
    }
}
