package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BettingMarketRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LiveMatchService {

    private static final int MAX_GOALS = 99;

    private final MatchRepository matchRepository;
    private final EventRepository eventRepository;
    private final BettingMarketRepository marketRepository;

    public record LiveScore(Long id, Integer home, Integer away, EventStatus status) { }

    @Transactional
    public Match start(Long matchId, Employee reporter) {
        requireEventReporter(reporter);
        Match match = lock(matchId);
        if (match.getStatus() != EventStatus.SCHEDULED) {
            throw new BettingException("live.error.not.scheduled");
        }
        if (!match.isStartable()) {
            throw new BettingException("live.error.too.early");
        }
        match.setStatus(EventStatus.LIVE);
        match.setHomeScore(0);
        match.setAwayScore(0);
        marketRepository.changeStatusByEvent(match, MarketStatus.OPEN, MarketStatus.SUSPENDED);
        return match;
    }

    @Transactional
    public Match updateScore(Long matchId, Integer homeScore, Integer awayScore, Employee reporter) {
        requireEventReporter(reporter);
        Match match = lock(matchId);
        if (!match.isLive()) {
            throw new BettingException("live.error.not.live");
        }
        if (homeScore == null || awayScore == null || homeScore < 0 || awayScore < 0
                || homeScore > MAX_GOALS || awayScore > MAX_GOALS) {
            throw new BettingException("live.error.score");
        }
        match.setHomeScore(homeScore);
        match.setAwayScore(awayScore);
        return match;
    }

    @Transactional(readOnly = true)
    public List<LiveScore> scores(List<Long> matchIds) {
        return matchRepository.findAllById(matchIds).stream()
                .map(m -> new LiveScore(m.getEventId(), m.getHomeScore(), m.getAwayScore(), m.getStatus()))
                .toList();
    }

    private static void requireEventReporter(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.EVENT_REPORTER) {
            throw new BettingException("error.event.reporter.only");
        }
    }

    private Match lock(Long matchId) {
        return eventRepository.lockById(matchId)
                .filter(Match.class::isInstance)
                .map(Match.class::cast)
                .orElseThrow(() -> new BettingException("error.not.match"));
    }
}
