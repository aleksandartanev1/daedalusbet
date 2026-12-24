package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "events")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public abstract class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long eventId;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTimeDate;

    @Column(nullable = false)
    private EventStatus status = EventStatus.SCHEDULED;


    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "entered_by")
    private Employee enteredBy;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL)
    @OrderBy("marketId")
    private List<BettingMarket> markets = new ArrayList<>();

    @OneToOne(mappedBy = "event", cascade = CascadeType.ALL)
    private ChatRoom chatRoom;

    public abstract boolean acceptsBets(LocalDateTime now);

    public BettingMarket getMainMarket() {
        return markets.isEmpty() ? null : markets.get(0);
    }

    public boolean isLive() { return status == EventStatus.LIVE; }

    public boolean isFinished() { return status == EventStatus.FINISHED; }
}