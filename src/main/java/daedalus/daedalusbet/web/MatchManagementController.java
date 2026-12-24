package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Club;
import daedalus.daedalusbet.model.EventStatus;
import daedalus.daedalusbet.model.Match;
import daedalus.daedalusbet.model.Season;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CatalogService;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.EventManagementService;
import daedalus.daedalusbet.service.EventService;
import daedalus.daedalusbet.service.MatchResultService;
import daedalus.daedalusbet.web.forms.MatchForm;
import daedalus.daedalusbet.web.forms.RescheduleForm;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/manage/matches")
@RequiredArgsConstructor
public class MatchManagementController {

    private final EventManagementService eventManagementService;
    private final EventService eventService;
    private final CatalogService catalogService;
    private final CurrentUserService currentUserService;
    private final MatchResultService matchResultService;

    @GetMapping
    public String schedule(Model model) {
        model.addAttribute("postponed", eventManagementService.postponedMatches());
        model.addAttribute("scheduled", eventService.upcomingMatches());
        model.addAttribute("live", eventService.liveMatches());
        model.addAttribute("finished", eventService.finishedMatches(null));
        return "manage-matches";
    }

    @GetMapping("/new")
    public String newMatch(@RequestParam(required = false) Long seasonId, Model model) {
        MatchForm form = new MatchForm();
        form.setSeasonId(seasonId);
        return renderNew(form, Map.of(), model);
    }

    // BindingResult: невалиден датум останува null и се пријавува како грешка во формата.
    @PostMapping("/new")
    public String createMatch(@ModelAttribute("form") MatchForm form, BindingResult binding, Model model,
                              RedirectAttributes redirect) {
        Map<String, String> errors = eventManagementService.validateMatch(form);
        if (!errors.isEmpty()) {
            return renderNew(form, errors, model);
        }
        try {
            eventManagementService.createMatch(form, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "match.created");
            return "redirect:/manage/matches";
        } catch (BettingException e) {
            return renderNew(form, Map.of("global", e.getMessage()), model);
        }
    }

    @GetMapping("/{id}")
    public String managedMatch(@PathVariable Long id, Model model) {
        Match match = findMatch(id);
        model.addAttribute("match", match);
        model.addAttribute("bets", matchResultService.bets(match));
        return "manage-match";
    }

    @GetMapping("/{id}/reschedule")
    public String rescheduleForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        return renderReschedule(findMatch(id), new RescheduleForm(), null, model, redirect);
    }

    @PostMapping("/{id}/reschedule")
    public String reschedule(@PathVariable Long id, @ModelAttribute("form") RescheduleForm form,
                             BindingResult binding, Model model, RedirectAttributes redirect) {
        try {
            eventManagementService.rescheduleMatch(id, form.getStartTime(), currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "match.rescheduled");
            return "redirect:/manage/matches/{id}";
        } catch (BettingException e) {
            return renderReschedule(findMatch(id), form, e.getMessage(), model, redirect);
        }
    }

    private String renderNew(MatchForm form, Map<String, String> errors, Model model) {
        List<Season> seasons = catalogService.seasons();
        Season selected = seasons.stream()
                .filter(s -> s.getSeasonId().equals(form.getSeasonId()))
                .findFirst().orElse(null);
        List<Club> clubs = selected == null ? List.of()
                : selected.getClubs().stream().sorted(Comparator.comparing(Club::getName)).toList();
        model.addAttribute("seasons", seasons);
        model.addAttribute("selectedSeason", selected);
        model.addAttribute("clubs", clubs);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        return "match-new";
    }

    private String renderReschedule(Match match, RescheduleForm form, String error, Model model,
                                    RedirectAttributes redirect) {
        if (match.getStatus() != EventStatus.POSTPONED) {
            redirect.addFlashAttribute("error", "manage.error.not.postponed");
            return "redirect:/manage/matches";
        }
        model.addAttribute("match", match);
        model.addAttribute("form", form);
        model.addAttribute("error", error);
        return "match-reschedule";
    }

    private Match findMatch(Long id) {
        return eventService.findMatch(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
