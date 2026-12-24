package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Bet;
import daedalus.daedalusbet.model.BetStatus;
import daedalus.daedalusbet.model.Match;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.EventService;
import daedalus.daedalusbet.service.MatchResultService;
import daedalus.daedalusbet.web.forms.FinalResultForm;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/manage/matches/{id}")
@RequiredArgsConstructor
public class MatchResultController {

    private final MatchResultService matchResultService;
    private final EventService eventService;
    private final CurrentUserService currentUserService;

    @GetMapping("/result")
    public String resultForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Match match = findMatch(id);
        FinalResultForm form = new FinalResultForm();
        form.setHomeScore(match.getHomeScore());
        form.setAwayScore(match.getAwayScore());
        return renderResult(match, form, null, model, redirect);
    }

    // BindingResult: невалиден број останува null и сервисот го пријавува како грешка.
    @PostMapping("/result")
    public String finish(@PathVariable Long id, @ModelAttribute("form") FinalResultForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        try {
            matchResultService.finish(id, form.getHomeScore(), form.getAwayScore(), form.getWinners(),
                    currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "result.saved");
            return "redirect:/manage/matches/{id}";
        } catch (BettingException e) {
            return renderResult(findMatch(id), form, e.getMessage(), model, redirect);
        }
    }

    @GetMapping("/cancel")
    public String cancelConfirm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Match match = findMatch(id);
        if (!match.isCancellable()) {
            redirect.addFlashAttribute("error", "result.error.cancel.status");
            return "redirect:/manage/matches/{id}";
        }
        List<Bet> open = matchResultService.bets(match).stream()
                .filter(b -> b.getStatus() == BetStatus.OPEN).toList();
        model.addAttribute("match", match);
        model.addAttribute("betCount", open.size());
        model.addAttribute("totalStake", open.stream().map(Bet::getStake).reduce(BigDecimal.ZERO, BigDecimal::add));
        return "match-cancel";
    }

    @PostMapping("/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            matchResultService.cancel(id, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "result.cancelled");
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/matches/{id}";
    }

    private String renderResult(Match match, FinalResultForm form, String error, Model model,
                                RedirectAttributes redirect) {
        if (!match.isFinishable()) {
            redirect.addFlashAttribute("error", "result.error.status");
            return "redirect:/manage/matches/{id}";
        }
        model.addAttribute("match", match);
        model.addAttribute("manualMarkets", matchResultService.manualMarkets(match));
        model.addAttribute("form", form);
        model.addAttribute("error", error);
        return "match-result";
    }

    private Match findMatch(Long id) {
        return eventService.findMatch(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
