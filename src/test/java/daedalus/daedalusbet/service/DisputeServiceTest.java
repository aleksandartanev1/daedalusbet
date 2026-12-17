package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DisputeServiceTest {

    private final DisputeRepository disputeRepository = mock(DisputeRepository.class);
    private final CustomerRepository customerRepository = mock(CustomerRepository.class);
    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final EventRepository eventRepository = mock(EventRepository.class);
    private final BetRepository betRepository = mock(BetRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final CurrentUserService currentUserService = new CurrentUserService(userRepository);
    private final EventCorrectionService eventCorrectionService = mock(EventCorrectionService.class);
    private final DisputeService service = new DisputeService(disputeRepository, customerRepository,
            employeeRepository, eventRepository, betRepository, currentUserService, eventCorrectionService);

    @Test
    void acceptRequiresAdminAndOfficialCorrection() {
        Employee admin = employee(1L, EmployeeRole.ADMIN);
        RealLifeEvent event = new RealLifeEvent();
        Dispute dispute = new Dispute(new Customer(), event, "Incorrect outcome", LocalDateTime.now());
        actAs(admin);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(disputeRepository.lockById(10L)).thenReturn(Optional.of(dispute));
        when(disputeRepository.save(dispute)).thenReturn(dispute);
        Map<Long, Long> results = Map.of(2L, 3L);

        assertSame(dispute, service.accept(10L, results, "Official correction"));

        assertEquals(DisputeStatus.ACCEPTED, dispute.getStatus());
        assertSame(admin, dispute.getReviewedBy());
        verify(eventCorrectionService).correctAndResettle(event, results, "Official correction", admin);
    }

    @Test
    void moderatorsCannotReviewDisputes() {
        Employee moderator = employee(2L, EmployeeRole.MODERATOR);
        actAs(moderator);
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(moderator));

        assertThrows(BettingException.class, () -> service.reject(10L));
        verify(disputeRepository, never()).lockById(any());
    }

    @Test
    void acceptRequiresAReasonableOfficialOutcomeNote() {
        Employee admin = employee(1L, EmployeeRole.ADMIN);
        actAs(admin);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(disputeRepository.lockById(10L)).thenReturn(Optional.of(
                new Dispute(new Customer(), new RealLifeEvent(), "Incorrect outcome", LocalDateTime.now())));

        assertThrows(BettingException.class, () -> service.accept(10L, Map.of(2L, 3L), "  "));
        verify(eventCorrectionService, never()).correctAndResettle(any(), any(), any(), any());
    }

    private static Employee employee(long id, EmployeeRole role) {
        Employee employee = new Employee();
        employee.setUserId(id);
        employee.setUsername("employee-" + id);
        employee.setRole(role);
        return employee;
    }

    private void actAs(Employee employee) {
        when(userRepository.findByUsername(employee.getUsername())).thenReturn(Optional.of(employee));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(employee.getUsername(), "password", List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
