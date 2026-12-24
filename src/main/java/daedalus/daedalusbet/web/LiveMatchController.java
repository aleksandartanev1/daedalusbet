package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Match;
import daedalus.daedalusbet.model.Performs;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.EventService;
import daedalus.daedalusbet.service.LiveMatchService;
import daedalus.daedalusbet.service.PlayerStatsService;
import daedalus.daedalusbet.web.forms.PlayerStatsForm;
import daedalus.daedalusbet.web.forms.ScoreForm;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manage/live")
@RequiredArgsConstructor
public class LiveMatchController {

    private final LiveMatchService liveMatchService;
    private final PlayerStatsService playerStatsService;
    private final EventService eventService;
    private final CurrentUserService currentUserService;

    @PostMapping("/{id}/start")
    public String start(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            liveMatchService.start(id, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "live.started");
            return "redirect:/manage/live/{id}";
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/manage/matches";
        }
    }

    @GetMapping("/{id}")
    public String match(@PathVariable Long id, Model model) {
        Match match = findMatch(id);
        model.addAttribute("match", match);
        model.addAttribute("clubs", List.of(match.getHomeClub(), match.getAwayClub()));
        model.addAttribute("rows", playerStatsService.players(match));
        return "manage-live-match";
    }

    // BindingResult: невалиден број останува null и сервисот го пријавува како грешка.
    @PostMapping("/{id}/score")
    public String score(@PathVariable Long id, @ModelAttribute("form") ScoreForm form, BindingResult binding,
                        RedirectAttributes redirect) {
        try {
            liveMatchService.updateScore(id, form.getHomeScore(), form.getAwayScore(),
                    currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "live.score.updated");
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/live/{id}";
    }

    @GetMapping("/{id}/players/{playerId}")
    public String statsForm(@PathVariable Long id, @PathVariable Long playerId, Model model) {
        Match match = findMatch(id);
        Performs stats = findRow(match, playerId).stats();
        PlayerStatsForm form = new PlayerStatsForm();
        if (stats != null) {
            form.setStarted(stats.isStarted());
            form.setMinutes(stats.getMinutes());
            form.setGoals(stats.getGoals());
            form.setAssists(stats.getAssists());
            form.setYellowCards(stats.getYellowCards());
            form.setRedCard(stats.isRedCard());
        }
        return renderStats(match, playerId, form, null, model);
    }

    @PostMapping("/{id}/players/{playerId}")
    public String saveStats(@PathVariable Long id, @PathVariable Long playerId,
                            @ModelAttribute("form") PlayerStatsForm form, BindingResult binding, Model model,
                            RedirectAttributes redirect) {
        try {
            if (binding.hasErrors()) {
                throw new BettingException("stats.error.number");
            }
            playerStatsService.save(id, playerId, form, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "stats.saved");
            return "redirect:/manage/live/{id}";
        } catch (BettingException e) {
            return renderStats(findMatch(id), playerId, form, e.getMessage(), model);
        }
    }

    private String renderStats(Match match, Long playerId, PlayerStatsForm form, String error, Model model) {
        PlayerStatsService.PlayerRow row = findRow(match, playerId);
        model.addAttribute("match", match);
        model.addAttribute("player", row.player());
        model.addAttribute("club", row.club());
        model.addAttribute("correction", row.stats() != null);
        model.addAttribute("editable", playerStatsService.isEditable(match, row));
        model.addAttribute("form", form);
        model.addAttribute("error", error);
        return "manage-player-stats";
    }

    private PlayerStatsService.PlayerRow findRow(Match match, Long playerId) {
        return playerStatsService.player(match, playerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Match findMatch(Long id) {
        return eventService.findMatch(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
