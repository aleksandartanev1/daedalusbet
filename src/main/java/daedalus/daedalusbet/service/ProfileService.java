package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.repository.CustomerRepository;
import daedalus.daedalusbet.repository.UserRepository;
import daedalus.daedalusbet.web.forms.LimitForm;
import daedalus.daedalusbet.web.forms.PasswordForm;
import daedalus.daedalusbet.web.forms.ProfileForm;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final String EMAIL_PATTERN = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Map<String, String> updateLimit(String username, LimitForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        BigDecimal limit = form.getDailyLimit();
        if (limit == null || limit.signum() <= 0 || limit.stripTrailingZeros().scale() > 2) {
            errors.put("dailyLimit", "account.error.limit");
            return errors;
        }
        lockedCustomer(username).setDailyLimit(limit);
        return errors;
    }

    @Transactional
    public Map<String, String> updateProfile(String username, ProfileForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        Customer customer = lockedCustomer(username);
        String newUsername = clean(form.getUsername());
        String newEmail = clean(form.getEmail());

        if (newUsername.length() < 3 || newUsername.length() > 30) {
            errors.put("username", "register.error.username");
        } else if (userRepository.existsByUsernameAndUserIdNot(newUsername, customer.getUserId())) {
            errors.put("username", "register.error.username.exists");
        }
        if (newEmail.length() > 255 || !newEmail.matches(EMAIL_PATTERN)) {
            errors.put("email", "register.error.email");
        } else if (userRepository.existsByEmailIgnoreCaseAndUserIdNot(newEmail, customer.getUserId())) {
            errors.put("email", "register.error.email.exists");
        }
        if (errors.isEmpty()) {
            customer.setUsername(newUsername);
            customer.setEmail(newEmail);
        }
        return errors;
    }

    @Transactional
    public Map<String, String> updatePassword(String username, PasswordForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        Customer customer = lockedCustomer(username);
        String current = form.getCurrentPassword() == null ? "" : form.getCurrentPassword();
        String password = form.getNewPassword() == null ? "" : form.getNewPassword();

        if (!passwordEncoder.matches(current, customer.getPassword())) {
            errors.put("currentPassword", "account.error.password.current");
        }
        if (password.length() < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            errors.put("newPassword", "register.error.password");
        } else if (!password.equals(form.getConfirmPassword())) {
            errors.put("confirmPassword", "account.error.password.confirm");
        }
        if (errors.isEmpty()) {
            customer.setPassword(passwordEncoder.encode(password));
        }
        return errors;
    }

    @Transactional(readOnly = true)
    public Customer customer(String username) {
        return userRepository.findByUsername(username)
                .filter(Customer.class::isInstance)
                .map(Customer.class::cast)
                .orElseThrow(() -> new BettingException("error.customers.only"));
    }

    private Customer lockedCustomer(String username) {
        return customerRepository.findByUsername(username)
                .orElseThrow(() -> new BettingException("error.customers.only"));
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
