package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Mute;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MuteRepository extends JpaRepository<Mute, Long> {

    List<Mute> findByCustomerOrderByStartsAtDesc(Customer customer);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Mute m where m.muteId = :muteId")
    Optional<Mute> lockById(@Param("muteId") Long muteId);

    @Query("""
            select m from Mute m
            where m.startsAt <= :now and (m.endsAt is null or m.endsAt > :now)
            order by m.startsAt desc
            """)
    List<Mute> findActive(@Param("now") LocalDateTime now);

    @Query("""
            select m from Mute m
            where m.customer = :customer and m.startsAt <= :now and (m.endsAt is null or m.endsAt > :now)
            order by case when m.endsAt is null then 1 else 0 end desc, m.endsAt desc
            """)
    List<Mute> findActiveFor(@Param("customer") Customer customer, @Param("now") LocalDateTime now);

    default Optional<Mute> activeFor(Customer customer, LocalDateTime now) {
        return findActiveFor(customer, now).stream().findFirst();
    }
}
