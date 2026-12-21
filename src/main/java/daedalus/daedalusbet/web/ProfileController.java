package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.service.LoginService;
import daedalus.daedalusbet.service.ProfileService;
import daedalus.daedalusbet.web.forms.LimitForm;
import daedalus.daedalusbet.web.forms.PasswordForm;
import daedalus.daedalusbet.web.forms.ProfileForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
@RequestMapping("/account")
public class ProfileController {

    private final ProfileService profileService;
    private final LoginService loginService;

    @GetMapping
    public String account(Principal principal, Model model) {
        Customer customer = profileService.customer(principal.getName());
        model.addAttribute("limitForm", limitForm(customer));
        model.addAttribute("profileForm", profileForm(customer));
        model.addAttribute("passwordForm", new PasswordForm());
        return showPage(customer, model);
    }

    @PostMapping("/limit")
    public String updateLimit(@ModelAttribute("limitForm") LimitForm form, BindingResult result,
                              Principal principal, Model model) {
        if (!result.hasErrors()) {
            profileService.updateLimit(principal.getName(), form).forEach(result::rejectValue);
        }
        if (result.hasErrors()) {
            Customer customer = profileService.customer(principal.getName());
            model.addAttribute("profileForm", profileForm(customer));
            model.addAttribute("passwordForm", new PasswordForm());
            return showPage(customer, model);
        }
        return "redirect:/account?limit";
    }

    @PostMapping("/profile")
    public String updateProfile(@ModelAttribute("profileForm") ProfileForm form, BindingResult result,
                                Principal principal, Model model,
                                HttpServletRequest request, HttpServletResponse response) {
        profileService.updateProfile(principal.getName(), form).forEach(result::rejectValue);
        if (result.hasErrors()) {
            Customer customer = profileService.customer(principal.getName());
            model.addAttribute("limitForm", limitForm(customer));
            model.addAttribute("passwordForm", new PasswordForm());
            return showPage(customer, model);
        }
        refreshLogin(form.getUsername().trim(), request, response);
        return "redirect:/account?profile";
    }

    @PostMapping("/password")
    public String updatePassword(@ModelAttribute("passwordForm") PasswordForm form, BindingResult result,
                                 Principal principal, Model model) {
        profileService.updatePassword(principal.getName(), form).forEach(result::rejectValue);
        if (result.hasErrors()) {
            Customer customer = profileService.customer(principal.getName());
            model.addAttribute("limitForm", limitForm(customer));
            model.addAttribute("profileForm", profileForm(customer));
            return showPage(customer, model);
        }
        return "redirect:/account?password";
    }

    private String showPage(Customer customer, Model model) {
        model.addAttribute("customer", customer);
        return "account";
    }

    private void refreshLogin(String username, HttpServletRequest request, HttpServletResponse response) {
        UserDetails user = loginService.loadUserByUsername(username);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
    }

    private static LimitForm limitForm(Customer customer) {
        LimitForm form = new LimitForm();
        form.setDailyLimit(customer.getDailyLimit());
        return form;
    }

    private static ProfileForm profileForm(Customer customer) {
        ProfileForm form = new ProfileForm();
        form.setUsername(customer.getUsername());
        form.setEmail(customer.getEmail());
        return form;
    }
}
