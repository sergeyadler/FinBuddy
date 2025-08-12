package com.sergeyadler.FinBuddy.service;

import com.sergeyadler.FinBuddy.dto.UserResponse;
import com.sergeyadler.FinBuddy.model.User;
import com.sergeyadler.FinBuddy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public Optional<User> findByEmailOrUsername(String rawKey) {
        if (rawKey == null) return Optional.empty();
        String key = rawKey.trim();
        String emailKey = key.toLowerCase(Locale.ROOT);

        // 1) пробуем как email (ignore case), 2) иначе ищем по username (ignore case)
        return userRepository.findByEmailIgnoreCase(emailKey)
                .or(() -> userRepository.findByUsernameIgnoreCase(key));
    }

    public List<UserResponse> allUsersSafe() {
        return StreamSupport.stream(userRepository.findAll().spliterator(), false)
                .map(UserResponse::from)
                .toList();
    }
}
