package com.sergeyadler.FinBuddy.configs;

import com.sergeyadler.FinBuddy.model.User;
import com.sergeyadler.FinBuddy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Collections;
import java.util.Locale;

@Configuration
@RequiredArgsConstructor
public class ApplicationConfiguration {

    private final UserRepository userRepository;

    @Bean
    public UserDetailsService userDetailsService() {
        return (String rawKey) -> {
            if (rawKey == null) throw new UsernameNotFoundException("User not found");
            String trimmed = rawKey.trim();
            String emailKey = trimmed.toLowerCase(Locale.ROOT);

            User user = userRepository.findByEmailIgnoreCase(emailKey)
                    .or(() -> userRepository.findByUsernameIgnoreCase(trimmed))
                    .orElseThrow(() -> new UsernameNotFoundException("User not found: " + rawKey));

            // ⬇️ НЕЛЬЗЯ использовать pattern var с суперклассом.
            if (user instanceof UserDetails) {
                return (UserDetails) user;  // просто каст
            }

            String principal = (user.getEmail() != null && !user.getEmail().isBlank())
                    ? user.getEmail()
                    : user.getUsername();

            return org.springframework.security.core.userdetails.User
                    .withUsername(principal)
                    .password(user.getPassword())
                    .authorities(Collections.emptyList())
                    .accountExpired(false)
                    .accountLocked(false)
                    .credentialsExpired(false)
                    .disabled(false)
                    .build();
        };
    }


    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService uds) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(uds);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }
}
