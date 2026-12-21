package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.web.forms.LimitForm;
import daedalus.daedalusbet.web.forms.PasswordForm;
import daedalus.daedalusbet.web.forms.ProfileForm;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProfileServiceTest {

    @Autowired
    ProfileService profileService;
    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void setsDailyLimit() {
        assertTrue(profileService.updateLimit("petar_k", limit("40.00")).isEmpty());
        assertEquals(new BigDecimal("40.00"), profileService.customer("petar_k").getDailyLimit());
    }

    @Test
    void rejectsInvalidDailyLimit() {
        assertEquals(Map.of("dailyLimit", "account.error.limit"), profileService.updateLimit("petar_k", limit("0")));
        assertEquals(Map.of("dailyLimit", "account.error.limit"), profileService.updateLimit("petar_k", limit("1.234")));
        assertEquals(new BigDecimal("100.00"), profileService.customer("petar_k").getDailyLimit());
    }

    @Test
    void updatesProfile() {
        assertTrue(profileService.updateProfile("petar_k", profile("petar_updated", "petar.updated@example.com")).isEmpty());
        Customer customer = profileService.customer("petar_updated");
        assertEquals("petar.updated@example.com", customer.getEmail());
    }

    @Test
    void keepsOwnUsernameAndEmail() {
        assertTrue(profileService.updateProfile("petar_k", profile("petar_k", "petar.k@mail.example")).isEmpty());
    }

    @Test
    void rejectsTakenUsernameAndEmail() {
        Map<String, String> errors = profileService.updateProfile("petar_k", profile("sara_m", "sara.m@mail.example"));
        assertEquals("register.error.username.exists", errors.get("username"));
        assertEquals("register.error.email.exists", errors.get("email"));
        assertEquals("petar.k@mail.example", profileService.customer("petar_k").getEmail());
    }

    @Test
    void changesPassword() {
        assertTrue(profileService.updatePassword("petar_k", password("daedalus123", "novalozinka1", "novalozinka1")).isEmpty());
        assertTrue(passwordEncoder.matches("novalozinka1", profileService.customer("petar_k").getPassword()));
    }

    @Test
    void rejectsWrongCurrentPassword() {
        Map<String, String> errors = profileService.updatePassword("petar_k", password("pogresna", "novalozinka1", "novalozinka1"));
        assertEquals(Map.of("currentPassword", "account.error.password.current"), errors);
        assertTrue(passwordEncoder.matches("daedalus123", profileService.customer("petar_k").getPassword()));
    }

    @Test
    void rejectsShortOrMismatchedNewPassword() {
        assertEquals("register.error.password",
                profileService.updatePassword("petar_k", password("daedalus123", "kratka", "kratka")).get("newPassword"));
        assertEquals("account.error.password.confirm",
                profileService.updatePassword("petar_k", password("daedalus123", "novalozinka1", "druga12345")).get("confirmPassword"));
    }

    private static LimitForm limit(String value) {
        LimitForm form = new LimitForm();
        form.setDailyLimit(new BigDecimal(value));
        return form;
    }

    private static ProfileForm profile(String username, String email) {
        ProfileForm form = new ProfileForm();
        form.setUsername(username);
        form.setEmail(email);
        return form;
    }

    private static PasswordForm password(String current, String newPassword, String confirm) {
        PasswordForm form = new PasswordForm();
        form.setCurrentPassword(current);
        form.setNewPassword(newPassword);
        form.setConfirmPassword(confirm);
        return form;
    }
}
