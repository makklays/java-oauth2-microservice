package com.techmatrix18.service;

import com.techmatrix18.dto.TokenResponseDto;
import com.techmatrix18.enums.Role;
import com.techmatrix18.model.Token;
import com.techmatrix18.repository.TokenRepository;
import com.techmatrix18.repository.UserRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Service layer for managing token-related operations.
 *
 * Provides methods for token.
 *
 * @author Alexander Kuziv <makklays@gmail.com>
 * @company TechMatrix18
 * @version 0.0.1
 * @since 27.01.2026
 */

@Service
public class TokenService {
    private final TokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;

    public TokenService(UserRepository userRepository, TokenRepository tokenRepository, JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.jwtTokenService = jwtTokenService;
    }

    // methods

    /**
     * Generates JWT access token and opaque refresh token.
     */
    public Mono<TokenResponseDto> generateTokens(Long userId,
                                                 String ipAddress,
                                                 String userAgent) {

        return userRepository.findById(userId)
                .map(user -> user.getRoles() != null ? user.getRoles() : Set.of(Role.USER))
                .map(roles -> {
                // If roles are null or empty, set ["USER"]
                List<String> rolesStr = (roles != null && !roles.isEmpty())
                    ? roles.stream().map(Role::name).toList()
                    : List.of("USER");

                // Generate JWT access token with roles
                return jwtTokenService.generateAccessToken(userId, rolesStr);
            })
            .flatMap(accessToken -> {
                // Create refresh token
                String refreshToken = UUID.randomUUID().toString();
                Instant expiresAt = Instant.now().plus(1, ChronoUnit.HOURS);

                // Save token to Database
                Token token = new Token();
                token.setUserId(userId);
                token.setToken(accessToken);
                token.setExpiredToken(expiresAt);
                token.setRefreshToken(refreshToken);
                token.setExpiredRefreshToken(expiresAt.plus(30, ChronoUnit.DAYS));
                token.setIpAddress(ipAddress);
                token.setUserAgent(userAgent);
                token.setRevoked(false);
                token.setCreatedAt(Instant.now());
                token.setUpdatedAt(Instant.now());

                return tokenRepository.save(token)
                    .map(saved -> new TokenResponseDto(accessToken, refreshToken, expiresAt));
            });
    }

    /**
     * Refresh tokens using refreshToken value.
     */
    public Mono<TokenResponseDto> refreshToken(String refreshToken,
                                               String ipAddress,
                                               String userAgent) {

        Instant now = Instant.now();

        return tokenRepository.findByRefreshTokenAndRevokedFalse(refreshToken)
            .filter(token -> token.getExpiredRefreshToken().isAfter(now))
            .flatMap(oldToken ->
                userRepository.findById(oldToken.getUserId())
                    .flatMap(user -> {
                        // Safe check for roles
                        List<String> rolesStr = (user.getRoles() != null && !user.getRoles().isEmpty())
                            ? user.getRoles().stream().map(Role::name).toList()
                            : List.of("USER");

                        String newAccessToken = jwtTokenService.generateAccessToken(oldToken.getUserId(), rolesStr);

                        String newRefreshToken = UUID.randomUUID().toString();
                        Instant newAccessExpiry = now.plus(1, ChronoUnit.HOURS);
                        Instant newRefreshExpiry = now.plus(30, ChronoUnit.DAYS);

                        oldToken.setRefreshToken(newRefreshToken);
                        oldToken.setExpiredRefreshToken(newRefreshExpiry);
                        oldToken.setIpAddress(ipAddress);
                        oldToken.setUserAgent(userAgent);
                        oldToken.setUpdatedAt(now);

                        return tokenRepository.save(oldToken)
                            .map(saved -> new TokenResponseDto(
                                newAccessToken,
                                newRefreshToken,
                                newAccessExpiry
                            ));
                    })
            );
    }
}

