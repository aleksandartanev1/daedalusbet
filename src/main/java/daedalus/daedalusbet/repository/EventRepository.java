package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {
}
