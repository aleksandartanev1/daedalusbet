package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
public class Match extends Event {

    private String round;

    private Integer homeScore;

    private Integer awayScore;


    @ManyToOne(optional = false)
    @JoinColumn(name = "season_id")
    private Season season;

    @ManyToOne(optional = false)
    @JoinColumn(name = "home_club_id")
    private Club homeClub;

    @ManyToOne(optional = false)
    @JoinColumn(name = "away_club_id")
    private Club awayClub;


    @Override
    public boolean acceptsBets(LocalDateTime now) {
        return getStatus() == EventStatus.SCHEDULED && now.isBefore(getStartTimeDate());
    }

    public static final int START_WINDOW_MINUTES = 30;


    public LocalDateTime getStartableFrom() {
        return getStartTimeDate().minusMinutes(START_WINDOW_MINUTES);
    }

    public boolean isStartable() {
        return getStatus() == EventStatus.SCHEDULED && !LocalDateTime.now().isBefore(getStartableFrom());
    }

    /** Конечен резултат се внесува за натпревар во тек, или за закажан чиј почеток поминал. */
    public boolean isFinishable() {
        return isLive() || getStatus() == EventStatus.SCHEDULED && !LocalDateTime.now().isBefore(getStartTimeDate());
    }

    public boolean isCancellable() {
        return isLive() || getStatus() == EventStatus.SCHEDULED || getStatus() == EventStatus.POSTPONED;
    }

    public Competition getCompetition() {
        return season.getCompetition();
    }

    public boolean hasScore() {
        return homeScore != null && awayScore != null;
    }


    public BetOption findOption(BoardColumn column) {
        return getMarkets().stream()
                .filter(market -> market.getName().equals(column.getMarketName()))
                .flatMap(market -> market.getOptions().stream())
                .filter(option -> option.getName().equals(column.getOptionName()))
                .findFirst()
                .orElse(null);
    }

    public int getOptionCount() {
        return getMarkets().stream().mapToInt(market -> market.getOptions().size()).sum();
    }
}