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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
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
        log.info("Попытка регистрации нового пользователя с email: {}", email);

        if (userRepository.existsByEmail(email)) {
            log.warn("Отказ в регистрации: email {} уже занят", email);
            throw new EmailAlreadyExistsException();
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(request.displayName())
                .createdAt(OffsetDateTime.now())
                .build();

        userRepository.save(user);
        log.info("Пользователь успешно зарегистрирован. ID: {}, Email: {}", user.getId(), user.getEmail());

        return issueTokens(user);
    }

    @Transactional
    public AuthResponseDto login(LoginRequestDto request) {
        log.info("Попытка входа в систему для email: {}", request.email());

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email()).orElseThrow(InvalidCredentialsException::new);

        log.info("Успешный вход в систему. ID: {}, Email: {}", user.getId(), user.getEmail());
        return issueTokens(user);
    }

    @Transactional
    public AuthResponseDto refresh(RefreshRequestDto request) {
        log.info("Запрос на обновление access токена");

        String rawRefresh = request.refreshToken();

        var stored = refreshTokenService.findByRawToken(rawRefresh)
                .orElseThrow(() -> {
                    log.warn("Отказ в обновлении токена: refresh токен не найден в БД");
                    return new InvalidTokenException("Refresh токен не найден");
                });

        if (stored.isExpired()) {
            log.warn("Отказ в обновлении токена: refresh токен просрочен (User ID: {})", stored.getUserId());
            throw new InvalidTokenException("Refresh токен просрочен");
        }

        String email;
        try {
            email = jwtService.extractUsername(rawRefresh);
        } catch (Exception e) {
            log.warn("Отказ в обновлении токена: неверный формат JWT");
            throw new InvalidTokenException("Неверный refresh токен");
        }

        User user = userRepository.findByEmail(email).orElseThrow(InvalidCredentialsException::new);

        if (!jwtService.isRefreshTokenValid(rawRefresh, user)) {
            log.warn("Отказ в обновлении токена: подпись не совпадает (User ID: {})", user.getId());
            throw new InvalidTokenException("Неверный refresh токен");
        }

        log.info("Access токен успешно обновлен для пользователя ID: {}", user.getId());
        String newAccess = jwtService.generateAccessToken(user);
        return new AuthResponseDto(newAccess, rawRefresh, jwtProperties.accessTokenExpiration() / 1000);
    }

    @Transactional
    public void logout(RefreshRequestDto request) {
        log.info("Запрос на выход из системы (удаление refresh токена)");
        refreshTokenService.deleteByRawToken(request.refreshToken());
    }

    private AuthResponseDto issueTokens(UserDetails user) {
        log.debug("Генерация новой пары токенов (access + refresh) для User ID: {}", ((User) user).getId());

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
