package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Employee;
import daedalus.daedalusbet.model.User;
import daedalus.daedalusbet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public Optional<User> getUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return userRepository.findByUsername(auth.getName());
    }

    public Optional<Customer> getCustomer() {
        return getUser().filter(Customer.class::isInstance).map(Customer.class::cast);
    }

    public Optional<Employee> getEmployee() {
        return getUser().filter(Employee.class::isInstance).map(Employee.class::cast);
    }

    public Customer requireCustomer() {
        return getCustomer().orElseThrow(() -> new BettingException("error.customers.only"));
    }

    public Employee requireEmployee() {
        return getEmployee().orElseThrow(() -> new BettingException("error.employees.only"));
    }
}
