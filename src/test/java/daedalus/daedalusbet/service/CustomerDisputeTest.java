package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.Dispute;
import daedalus.daedalusbet.model.DisputeStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CustomerDisputeTest {

    @Autowired
    DisputeService disputeService;

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listsOnlyResolvedFinishedEvents() {
        login("sara_m");
        assertEquals(List.of(5L, 9L), disputeService.disputableEvents().stream().map(e -> e.getEventId()).toList());
    }

    @Test
    void raisesDisputeForResolvedEvent() {
        login("sara_m");
        Dispute dispute = disputeService.raise(5L, "Барам повторна проверка на официјалното соопштение.");
        assertEquals(DisputeStatus.OPEN, dispute.getStatus());
        assertEquals("sara_m", dispute.getRaisedBy().getUsername());
        assertEquals(dispute.getDisputeId(), disputeService.myDisputes().get(0).getDisputeId());
    }

    @Test
    void rejectsUnresolvedEventEmptyReasonAndSecondOpenDispute() {
        login("sara_m");
        assertEquals("dispute.error.event.unresolved",
                assertThrows(BettingException.class, () -> disputeService.raise(6L, "Причина")).getMessage());
        assertEquals("dispute.error.reason",
                assertThrows(BettingException.class, () -> disputeService.raise(5L, "  ")).getMessage());
        assertEquals("dispute.error.reason",
                assertThrows(BettingException.class, () -> disputeService.raise(5L, "x".repeat(1001))).getMessage());
        disputeService.raise(5L, "Прв приговор");
        assertEquals("dispute.error.already.open",
                assertThrows(BettingException.class, () -> disputeService.raise(5L, "Втор приговор")).getMessage());
    }

    @Test
    void clientSeesOnlyOwnDisputes() {
        login("elena_d");
        assertEquals(List.of(2L), disputeService.myDisputes().stream().map(Dispute::getDisputeId).toList());
        Dispute dispute = disputeService.myDispute(2L);
        assertEquals(DisputeStatus.OPEN, dispute.getStatus());
        assertNotNull(dispute.getEvent().getRules());
        assertThrows(BettingException.class, () -> disputeService.myDispute(3L));
    }

    private static void login(String username) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                username, null, AuthorityUtils.createAuthorityList("ROLE_CUSTOMER")));
    }
}
