package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Dispute;
import daedalus.daedalusbet.model.DisputeStatus;
import daedalus.daedalusbet.model.RealLifeEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {

    List<Dispute> findByStatusOrderByCreatedAt(DisputeStatus status);

    List<Dispute> findByEventAndRaisedByOrderByCreatedAtDesc(RealLifeEvent event, Customer raisedBy);

    boolean existsByEventAndRaisedByAndStatus(RealLifeEvent event, Customer raisedBy, DisputeStatus status);
}
