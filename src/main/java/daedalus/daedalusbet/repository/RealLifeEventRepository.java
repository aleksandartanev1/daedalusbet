package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.EventStatus;
import daedalus.daedalusbet.model.RealLifeEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RealLifeEventRepository extends JpaRepository<RealLifeEvent, Long> {

    @Query("""
            select distinct e from RealLifeEvent e left join e.topics t
            where :topicId is null or t.topicId = :topicId
            order by e.closesAt desc
            """)
    List<RealLifeEvent> findByTopic(Long topicId);

    List<RealLifeEvent> findByResolvedByIsNullOrderByClosesAt();

    List<RealLifeEvent> findByResolvedAtIsNullAndStatusInOrderByResolutionDeadline(Collection<EventStatus> statuses);

    List<RealLifeEvent> findByResolvedAtIsNullAndStatusInAndResolutionDeadlineBeforeOrderByResolutionDeadline(
            Collection<EventStatus> statuses, LocalDateTime now);

    List<RealLifeEvent> findByResolvedAtIsNotNullAndStatusOrderByResolvedAtDesc(EventStatus status);

    List<RealLifeEvent> findByStatusAndResolvedAtGreaterThanEqualAndResolvedAtLessThanOrderByResolvedAtDesc(
            EventStatus status, LocalDateTime from, LocalDateTime to);

    List<RealLifeEvent> findByResolvedAtGreaterThanEqualAndResolvedAtLessThanOrderByResolvedAt(
            LocalDateTime from, LocalDateTime to);

    List<RealLifeEvent> findByResolvedByIsNullAndClosesAtGreaterThanEqualAndClosesAtLessThanOrderByClosesAt(
            LocalDateTime from, LocalDateTime to);
}
