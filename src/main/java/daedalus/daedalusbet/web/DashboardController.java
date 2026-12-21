package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.service.AccountService;
import daedalus.daedalusbet.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final CurrentUserService currentUserService;
    private final AccountService accountService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("user", currentUserService.getUser().orElseThrow());
        Customer customer = currentUserService.getCustomer().orElse(null);
        model.addAttribute("customer", customer);
        if (customer != null) {
            model.addAttribute("betStats", accountService.betsByStatus(customer));
        }
        model.addAttribute("employee", currentUserService.getEmployee().orElse(null));
        return "dashboard";
    }
}
