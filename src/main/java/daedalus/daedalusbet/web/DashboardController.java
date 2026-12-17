package daedalus.daedalusbet.web;

import daedalus.daedalusbet.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final CurrentUserService currentUserService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("user", currentUserService.getUser().orElseThrow());
        model.addAttribute("customer", currentUserService.getCustomer().orElse(null));
        model.addAttribute("employee", currentUserService.getEmployee().orElse(null));
        return "dashboard";
    }
}
