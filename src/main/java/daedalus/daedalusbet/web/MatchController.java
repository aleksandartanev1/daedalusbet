package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.BetOption;
import daedalus.daedalusbet.model.EventStatus;
import daedalus.daedalusbet.model.Match;
import daedalus.daedalusbet.service.EventService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/matches")
@RequiredArgsConstructor
public class MatchController {

    private static final int CALENDAR_DAYS = 14;

    private final EventService eventService;

    @GetMapping
    public String search(@RequestParam(required = false) Long sportId,
                         @RequestParam(required = false) Long competitionId,
                         @RequestParam(required = false) EventStatus status,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                         @RequestParam(defaultValue = "") String club,
                         Model model) {
        model.addAttribute("sports", eventService.sports());
        model.addAttribute("competitions", eventService.competitions(sportId));
        model.addAttribute("statuses", EventStatus.values());
        model.addAttribute("matches",
                eventService.searchMatches(sportId, competitionId, status, day, List.of(club)));
        model.addAttribute("sportId", sportId);
        model.addAttribute("competitionId", competitionId);
        model.addAttribute("status", status);
        model.addAttribute("day", day);
        model.addAttribute("club", club);
        return "matches";
    }

    @GetMapping("/calendar")
    public String calendar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           Model model) {
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end = to == null ? start.plusDays(CALENDAR_DAYS) : to;
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("invalidPeriod", end.isBefore(start));
        model.addAttribute("matchesByDay", eventService.upcomingMatches(start, end).stream()
                .collect(Collectors.groupingBy(m -> m.getStartTimeDate().toLocalDate(),
                        LinkedHashMap::new, Collectors.toList())));
        return "calendar";
    }

    @GetMapping("/live")
    public String live(Model model) {
        model.addAttribute("matches", eventService.liveMatches());
        return "live";
    }

    @GetMapping("/{id}")
    public String match(@PathVariable Long id,
                        @RequestParam(required = false) String tab,
                        HttpServletRequest request, Model model) {
        Match match = eventService.findMatch(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean bettable = match.acceptsBets(LocalDateTime.now());
        String defaultTab = match.isLive() || match.isFinished() ? "stats" : "markets";
        model.addAttribute("match", match);
        model.addAttribute("tab", tab == null ? defaultTab : tab);
        model.addAttribute("canBet", request.getUserPrincipal() == null || request.isUserInRole("CUSTOMER"));
        model.addAttribute("clubs", List.of(match.getHomeClub(), match.getAwayClub()));
        model.addAttribute("playersByClub", eventService.performances(match).stream()
                .collect(Collectors.groupingBy(p -> p.getClub().getClubId())));
        model.addAttribute("optionsByMarket", !bettable ? Map.of() : eventService.openOptions(id).stream()
                .collect(Collectors.groupingBy(BetOption::getMarket, LinkedHashMap::new, Collectors.toList())));
        return "match";
    }
}
