package com.jobtracker.service;

import com.jobtracker.entity.User;
import com.jobtracker.repository.UserRepository;
import com.jobtracker.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    public Map<String, Object> register(String name, String email, String password) {
        if (userRepo.existsByEmail(email))
            throw new IllegalArgumentException("Email already in use");

        var user = User.builder()
                .name(name)
                .email(email)
                .password(encoder.encode(password))
                .build();
        userRepo.save(user);

        var details = userDetailsService.loadUserByUsername(email);
        return Map.of(
                "token", jwtUtils.generateToken(details),
                "tokenType", "Bearer",
                "email", email,
                "name", name,
                "userId", user.getId()
        );
    }

    public Map<String, Object> login(String email, String password) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        var user = userRepo.findByEmail(email).orElseThrow();
        var details = userDetailsService.loadUserByUsername(email);
        return Map.of(
                "token", jwtUtils.generateToken(details),
                "tokenType", "Bearer",
                "email", email,
                "name", user.getName(),
                "userId", user.getId()
        );
    }
}
