package daedalus.daedalusbet.web;

import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private static final int UPCOMING_LIMIT = 5;
    private static final int FINISHED_LIMIT = 5;

    private final EventService eventService;
    private final CurrentUserService currentUserService;

    @GetMapping("/")
    public String home(Model model) {
        LocalDateTime now = LocalDateTime.now();
        model.addAttribute("user", currentUserService.getUser().orElse(null));
        model.addAttribute("customer", currentUserService.getCustomer().orElse(null));
        model.addAttribute("live", eventService.liveMatches());
        model.addAttribute("upcoming", eventService.upcomingMatches().stream()
                .filter(m -> m.getStartTimeDate().isAfter(now))
                .limit(UPCOMING_LIMIT)
                .toList());
        model.addAttribute("finished", eventService.finishedMatches(null).stream().limit(FINISHED_LIMIT).toList());
        return "index";
    }
}
