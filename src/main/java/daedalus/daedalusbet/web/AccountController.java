package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Bet;
import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.service.AccountService;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final CurrentUserService currentUserService;

    @GetMapping("/bets")
    public String bets(Model model) {
        Customer customer = currentUserService.requireCustomer();
        model.addAttribute("customer", customer);
        model.addAttribute("bets", accountService.bets(customer));
        return "bets";
    }

    @GetMapping("/bets/{id}")
    public String bet(@PathVariable Long id, Model model) {
        Customer customer = currentUserService.requireCustomer();
        try {
            Bet bet = accountService.bet(id, customer);
            model.addAttribute("bet", bet);
            model.addAttribute("transactions", accountService.betTransactions(bet));
            return "bet";
        } catch (BettingException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/transactions")
    public String transactions(Model model) {
        Customer customer = currentUserService.requireCustomer();
        model.addAttribute("customer", customer);
        model.addAttribute("transactions", accountService.transactions(customer));
        model.addAttribute("from", LocalDate.now().withDayOfMonth(1).minusMonths(2));
        model.addAttribute("to", LocalDate.now());
        return "transactions";
    }

    @GetMapping("/transactions/export")
    public ResponseEntity<byte[]> export(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Customer customer = currentUserService.requireCustomer();
        try {
            String csv = accountService.transactionsCsv(customer, from, to);
            String fileName = "transakcii_" + from + "_" + to + ".csv";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                    .body(csv.getBytes(StandardCharsets.UTF_8));
        } catch (BettingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/stats")
    public String stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        Model model) {
        Customer customer = currentUserService.requireCustomer();
        LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        try {
            model.addAttribute("stats", accountService.stats(customer, start, end));
        } catch (BettingException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "stats";
    }
}
