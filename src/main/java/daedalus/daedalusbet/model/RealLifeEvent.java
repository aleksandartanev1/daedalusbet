package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "real_life_events")
@Getter
@Setter
@NoArgsConstructor
public class RealLifeEvent extends Event {

    private String location;

    @Column(nullable = false, length = 2000)
    private String rules;

    @Column(nullable = false)
    private String resolutionSource;


    @Column(nullable = false)
    private LocalDateTime closesAt;

    @Column(nullable = false)
    private LocalDateTime resolutionDeadline;


    @ManyToMany
    @JoinTable(name = "real_life_event_topics",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_id"))
    private Set<RealLifeTopic> topics = new HashSet<>();


    @ManyToOne
    @JoinColumn(name = "resolved_by")
    private Employee resolvedBy;

    private LocalDateTime resolvedAt;

    @Column(length = 1000)
    private String outcomeNote;

    @Override
    public boolean acceptsBets(LocalDateTime now) {
        return getStatus() == EventStatus.SCHEDULED
                && !now.isBefore(getStartTimeDate())
                && now.isBefore(closesAt);
    }

    public boolean isResolved() {
        return resolvedBy != null;
    }


    public String getWinningOption() {
        return getMarkets().stream()
                .flatMap(market -> market.getOptions().stream())
                .filter(option -> option.getResult() == OptionResult.WON)
                .map(BetOption::getName)
                .findFirst()
                .orElse(null);
    }
}