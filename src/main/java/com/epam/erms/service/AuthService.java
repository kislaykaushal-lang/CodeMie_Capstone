package com.epam.erms.service;

import com.epam.erms.common.ApiException;
import com.epam.erms.domain.Role;
import com.epam.erms.domain.User;
import com.epam.erms.repository.UserRepository;
import com.epam.erms.security.JwtService;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    public record LoginResult(String token, Long userId, String username, Set<Role> roles) {
    }

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public LoginResult login(String username, String password) {
        User user = users.findByUsername(username)
                .filter(u -> u.active && encoder.matches(password, u.passwordHash))
                .orElseThrow(ApiException::unauthorized);
        return new LoginResult(jwt.issue(user), user.id, user.username, user.roles);
    }
}
