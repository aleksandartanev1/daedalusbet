package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Transaction;
import daedalus.daedalusbet.model.TransactionType;
import daedalus.daedalusbet.repository.TransactionRepository;
import daedalus.daedalusbet.repository.UserRepository;
import daedalus.daedalusbet.web.forms.RegisterForm;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final BigDecimal STARTING_BALANCE = new BigDecimal("300.00");
    private static final int MIN_AGE = 18;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72; 
    private static final String EMAIL_PATTERN = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public Map<String, String> validate(RegisterForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        String username = clean(form.getUsername());
        String email = clean(form.getEmail());
        String password = form.getPassword() == null ? "" : form.getPassword();

        if (username.length() < 3 || username.length() > 30) {
            errors.put("username", "register.error.username");
        } else if (userRepository.existsByUsername(username)) {
            errors.put("username", "register.error.username.exists");
        }
        if (email.length() > 255 || !email.matches(EMAIL_PATTERN)) {
            errors.put("email", "register.error.email");
        } else if (userRepository.existsByEmailIgnoreCase(email)) {
            errors.put("email", "register.error.email.exists");
        }
        if (password.length() < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            errors.put("password", "register.error.password");
        }
        if (form.getDateOfBirth() == null
                || form.getDateOfBirth().isAfter(LocalDate.now().minusYears(MIN_AGE))) {
            errors.put("dateOfBirth", "register.error.age");
        }
        return errors;
    }

    @Transactional
    public Customer register(RegisterForm form) {
        Customer customer = new Customer();
        customer.setUsername(clean(form.getUsername()));
        customer.setEmail(clean(form.getEmail()));
        customer.setPassword(passwordEncoder.encode(form.getPassword()));
        customer.setDateOfBirth(form.getDateOfBirth());
        customer.setBalance(STARTING_BALANCE);
        userRepository.save(customer);
        transactionRepository.save(new Transaction(
                customer, null, TransactionType.DEPOSIT, STARTING_BALANCE, LocalDateTime.now()));
        return customer;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
