package com.sergeyadler.FinBuddy.security;

import com.sergeyadler.FinBuddy.model.User;
import com.sergeyadler.FinBuddy.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUserProvider {
    private final UserService userService;

    public User getCurrentUserOrThrow() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new IllegalStateException("Unauthenticated");
        }

        String key;
        Object principal = auth.getPrincipal();
        if (principal instanceof org.springframework.security.core.userdetails.UserDetails ud) {
            key = ud.getUsername();            // <- самый надёжный путь
        } else {
            key = auth.getName();              // <- fallback
        }

        return userService.findByEmailOrUsername(key)
                .orElseThrow(() -> new IllegalStateException("User not found: " + key));
    }
}

