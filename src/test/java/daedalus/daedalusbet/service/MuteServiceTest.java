package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.CustomerRepository;
import daedalus.daedalusbet.repository.MuteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MuteServiceTest {

    private final MuteRepository muteRepository = mock(MuteRepository.class);
    private final CustomerRepository customerRepository = mock(CustomerRepository.class);
    private final MuteService service = new MuteService(muteRepository, customerRepository);

    private final Employee moderator = employee(EmployeeRole.MODERATOR);
    private final Customer customer = new Customer();

    @BeforeEach
    void seed() {
        when(customerRepository.lockByIds(List.of(8L))).thenReturn(List.of(customer));
        when(muteRepository.save(any(Mute.class))).thenAnswer(call -> call.getArgument(0));
        when(muteRepository.activeFor(any(Customer.class), any(LocalDateTime.class))).thenReturn(Optional.empty());
    }

    @Test
    void issuesTimedAndIndefiniteMute() {
        Mute day = service.mute(8L, MuteDuration.DAY, " Навредлив јазик ", moderator);
        assertSame(customer, day.getCustomer());
        assertSame(moderator, day.getIssuedBy());
        assertEquals("Навредлив јазик", day.getReason());
        assertEquals(day.getStartsAt().plusHours(24), day.getEndsAt());

        assertTrue(service.mute(8L, MuteDuration.INDEFINITE, "Спам", moderator).isPermanent());
    }

    @Test
    void rejectsInvalidMute() {
        assertRejected("mute.error.customer", 99L, MuteDuration.DAY, "Спам", moderator);
        assertRejected("mute.error.duration", 8L, null, "Спам", moderator);
        assertRejected("mute.error.reason", 8L, MuteDuration.DAY, " ", moderator);
        assertRejected("mute.error.reason", 8L, MuteDuration.DAY, "x".repeat(501), moderator);
        assertRejected("mute.error.moderator.only", 8L, MuteDuration.DAY, "Спам",
                employee(EmployeeRole.EVENT_REPORTER));
        when(muteRepository.activeFor(any(Customer.class), any(LocalDateTime.class)))
                .thenReturn(Optional.of(new Mute()));
        assertRejected("mute.error.already.active", 8L, MuteDuration.DAY, "Спам", moderator);
    }

    @Test
    void liftEndsMuteWithoutDeletingIt() {
        Mute mute = new Mute(customer, moderator, "Спам", LocalDateTime.now().minusDays(1), null);
        when(muteRepository.lockById(2L)).thenReturn(Optional.of(mute));

        assertFalse(service.lift(2L, moderator));

        assertNotNull(mute.getEndsAt());
        assertFalse(mute.isActive(LocalDateTime.now()));
        assertThrows(BettingException.class, () -> service.lift(2L, moderator));
        assertThrows(BettingException.class, () -> service.lift(3L, moderator));
    }

    private void assertRejected(String key, Long customerId, MuteDuration duration, String reason, Employee by) {
        BettingException e = assertThrows(BettingException.class,
                () -> service.mute(customerId, duration, reason, by));
        assertEquals(key, e.getMessage());
    }

    private static Employee employee(EmployeeRole role) {
        return new Employee(2, "user", "user@example.com", "x", LocalDate.of(1990, 1, 1), role);
    }
}
