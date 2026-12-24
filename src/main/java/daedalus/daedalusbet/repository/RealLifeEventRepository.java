package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.EventStatus;
import daedalus.daedalusbet.model.RealLifeEvent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RealLifeEventRepository extends JpaRepository<RealLifeEvent, Long> {

    @EntityGraph(attributePaths = "chatRoom")
    @Query("""
            select distinct e from RealLifeEvent e left join e.topics t
            where :topicId is null or t.topicId = :topicId
            order by e.closesAt desc
            """)
    List<RealLifeEvent> findByTopic(Long topicId);

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByResolvedByIsNullOrderByClosesAt();

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByResolvedAtIsNullAndStatusInOrderByResolutionDeadline(Collection<EventStatus> statuses);

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByResolvedAtIsNullAndStatusInAndResolutionDeadlineBeforeOrderByResolutionDeadline(
            Collection<EventStatus> statuses, LocalDateTime now);

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByResolvedAtIsNotNullAndStatusOrderByResolvedAtDesc(EventStatus status);

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByStatusAndResolvedAtGreaterThanEqualAndResolvedAtLessThanOrderByResolvedAtDesc(
            EventStatus status, LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByResolvedAtGreaterThanEqualAndResolvedAtLessThanOrderByResolvedAt(
            LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = "chatRoom")
    List<RealLifeEvent> findByResolvedByIsNullAndClosesAtGreaterThanEqualAndClosesAtLessThanOrderByClosesAt(
            LocalDateTime from, LocalDateTime to);
}
