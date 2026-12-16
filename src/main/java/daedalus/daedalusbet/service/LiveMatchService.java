package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.EventStatus;
import daedalus.daedalusbet.model.Match;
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

    public record LiveScore(Long id, Integer home, Integer away, EventStatus status) { }

    @Transactional
    public Match start(Long matchId) {
        Match match = find(matchId);
        if (match.getStatus() != EventStatus.SCHEDULED) {
            throw new BettingException("live.error.not.scheduled");
        }
        if (!match.isStartable()) {
            throw new BettingException("live.error.too.early");
        }
        match.setStatus(EventStatus.LIVE);
        match.setHomeScore(0);
        match.setAwayScore(0);
        return match;
    }

    @Transactional
    public Match updateScore(Long matchId, int homeScore, int awayScore) {
        Match match = find(matchId);
        if (!match.isLive()) {
            throw new BettingException("live.error.not.live");
        }
        if (homeScore < 0 || awayScore < 0 || homeScore > MAX_GOALS || awayScore > MAX_GOALS) {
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

    private Match find(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new BettingException("error.not.match"));
    }
}
