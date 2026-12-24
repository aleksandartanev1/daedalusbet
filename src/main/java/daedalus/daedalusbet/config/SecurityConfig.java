package daedalus.daedalusbet.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/register", "/login", "/error", "/css/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers(HttpMethod.GET, "/matches/**", "/events/**").permitAll()
                        .requestMatchers("/bets/**", "/transactions/**", "/stats/**", "/account/**", "/disputes/**").hasRole("CUSTOMER")
                        .requestMatchers("/admin/disputes/**").hasRole("ADMIN")
                        .requestMatchers("/manage/matches/**", "/manage/events/**", "/manage/live/**").hasRole("EVENT_REPORTER")
                        .requestMatchers("/manage/mutes/**", "/manage/chats/**").hasRole("MODERATOR")
                        .requestMatchers("/manage/**").hasRole("ODDS_MANAGER")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                );
        return http.build();
    }
}
