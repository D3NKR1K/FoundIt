package com.foundit.backend.auth.service;

import com.foundit.backend.auth.dto.AuthResponseDto;
import com.foundit.backend.auth.dto.LoginRequestDto;
import com.foundit.backend.auth.dto.RefreshRequestDto;
import com.foundit.backend.auth.dto.RegisterRequestDto;
import com.foundit.backend.auth.exception.EmailAlreadyExistsException;
import com.foundit.backend.auth.exception.InvalidCredentialsException;
import com.foundit.backend.auth.exception.InvalidTokenException;
import com.foundit.backend.config.JwtProperties;
import com.foundit.backend.user.entity.User;
import com.foundit.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final RefreshTokenService refreshTokenService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponseDto register(RegisterRequestDto request) {
        String email = request.email();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(request.displayName())
                .createdAt(OffsetDateTime.now())
                .build();

        userRepository.save(user);
        return issueTokens(user);
    }

    @Transactional
    public AuthResponseDto login(LoginRequestDto request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email()).orElseThrow(InvalidCredentialsException::new);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponseDto refresh(RefreshRequestDto request) {
        String rawRefresh = request.refreshToken();

        var stored = refreshTokenService.findByRawToken(rawRefresh)
                .orElseThrow(() -> new InvalidTokenException("Refresh токен не найден"));

        if (stored.isExpired()) {
            throw new InvalidTokenException("Refresh токен просрочен");
        }

        String email;
        try {
            email = jwtService.extractUsername(rawRefresh);
        } catch (Exception e) {
            throw new InvalidTokenException("Неверный refresh токен");
        }

        User user = userRepository.findByEmail(email).orElseThrow(InvalidCredentialsException::new);

        if (!jwtService.isRefreshTokenValid(rawRefresh, user)) {
            throw new InvalidTokenException("Неверный refresh токен");
        }

        String newAccess = jwtService.generateAccessToken(user);
        return new AuthResponseDto(newAccess, rawRefresh, jwtProperties.accessTokenExpiration() / 1000);
    }

    @Transactional
    public void logout(RefreshRequestDto request) {
        refreshTokenService.deleteByRawToken(request.refreshToken());
    }

    private AuthResponseDto issueTokens(UserDetails user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        OffsetDateTime refreshExpiresAt = jwtService.extractExpiration(refreshToken);
        refreshTokenService.store(((User) user).getId(), refreshToken, refreshExpiresAt);

        return new AuthResponseDto(
                accessToken,
                refreshToken,
                jwtProperties.accessTokenExpiration() / 1000
        );
    }
}
