package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Dispute;
import daedalus.daedalusbet.model.DisputeStatus;
import daedalus.daedalusbet.model.RealLifeEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {

    List<Dispute> findByStatusOrderByCreatedAt(DisputeStatus status);

    List<Dispute> findByRaisedByOrderByCreatedAtDesc(Customer raisedBy);

    Optional<Dispute> findByDisputeIdAndRaisedBy(Long disputeId, Customer raisedBy);

    List<Dispute> findByEventAndRaisedByOrderByCreatedAtDesc(RealLifeEvent event, Customer raisedBy);

    boolean existsByEventAndRaisedByAndStatus(RealLifeEvent event, Customer raisedBy, DisputeStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Dispute d where d.disputeId = :disputeId")
    Optional<Dispute> lockById(@Param("disputeId") Long disputeId);
}
