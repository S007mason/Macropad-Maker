package com.macropadsmaker.service;

import com.macropadsmaker.dto.Dtos.*;
import com.macropadsmaker.exception.ApiException;
import com.macropadsmaker.model.User;
import com.macropadsmaker.repository.UserRepository;
import com.macropadsmaker.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users; this.encoder = encoder; this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email())) throw new ApiException(HttpStatus.CONFLICT, "Ese email ya está registrado");
        User u = new User();
        u.setEmail(r.email().trim().toLowerCase());
        u.setDisplayName(r.displayName().trim());
        u.setPasswordHash(encoder.encode(r.password()));
        users.save(u);
        return response(u);
    }

    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim()).orElse(null);
        if (u == null || !encoder.matches(r.password(), u.getPasswordHash()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
        return response(u);
    }

    /** Cierra sesión de forma real: invalida todos los tokens emitidos al incrementar token_version. */
    @Transactional
    public void logout(Long userId) {
        users.findById(userId).ifPresent(u -> u.setTokenVersion(u.getTokenVersion() + 1));
    }

    private AuthResponse response(User u) {
        return new AuthResponse(jwt.create(u), new UserInfo(u.getId(), u.getEmail(), u.getDisplayName()));
    }
}
