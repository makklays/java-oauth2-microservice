package com.techmatrix18.controller;

import com.techmatrix18.dto.RefreshTokenRequestDto;
import com.techmatrix18.dto.UserRegistrationDto;
import com.techmatrix18.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import com.techmatrix18.dto.LoginRequestDto;
import com.techmatrix18.dto.TokenResponseDto;
import com.techmatrix18.model.User;
import com.techmatrix18.service.TokenService;
import com.techmatrix18.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Set;

/**
 * REST controller for managing users.
 * Exposes endpoints for retrieving and manipulating user data.
 *
 * @author Alexander Kuziv <makklays@gmail.com>
 * @company TechMatrix18
 * @version 0.0.1
 * @since 22.01.2026
 */

@RestController
@RequestMapping("/api/v1/oauth2")
@CrossOrigin(origins = "*")
public class AuthController {
    private final UserService userService;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    public AuthController(UserService userService, TokenService tokenService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Test endpoint to verify the controller is working.
     * Проверить работу контроллера.
     */
    @GetMapping("/test")
    public Mono<ResponseEntity<String>> test() {
        return Mono.just(ResponseEntity.ok("Hello! OAuth API is working!"));
    }

    /**
     * Registers a new user and returns access and refresh tokens.
     *
     * @param request   user registration data (username, email, password, etc.)
     * @param httpRequest HTTP request (to extract IP and User-Agent)
     * @return a Mono emitting ResponseEntity with TokenResponseDto if successful, or BAD_REQUEST
     */
    @PostMapping("/registration")
    public Mono<ResponseEntity<TokenResponseDto>> registration(@RequestBody UserRegistrationDto request,
                                                     ServerHttpRequest httpRequest) {
        // Create a new User from DTO
        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password())); // Hash the password
        user.setMobile(request.mobile());
        user.setGender(request.gender());
        user.setRoles(request.roles() != null && !request.roles().isEmpty()
                ? request.roles()
                : Set.of(Role.USER));                                 // По умолчанию USER, если не передано иное
        user.setAge(request.age() != null ? request.age() : null);

        String ip = extractClientIp(httpRequest);
        String userAgent = httpRequest.getHeaders().getFirst("User-Agent");

        return userService.register(user)
                .flatMap(savedUser -> tokenService.generateTokens(savedUser.getId(), ip, userAgent))
                .map(tokenResponse -> ResponseEntity.status(HttpStatus.CREATED).body(tokenResponse));
    }

    /**
     * Authenticates a user and returns access and refresh tokens.
     */
    @PostMapping("/login")
    public Mono<ResponseEntity<TokenResponseDto>> login(@RequestBody LoginRequestDto request,
                                                        ServerHttpRequest httpRequest) {
        String ip = extractClientIp(httpRequest);
        String userAgent = httpRequest.getHeaders().getFirst("User-Agent");

        return userService.authenticate(request.username(), request.password())
                .flatMap(user -> tokenService.generateTokens(user.getId(), ip, userAgent))
                .map(ResponseEntity::ok)
                .switchIfEmpty(Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()));
    }

    /**
     * Refreshes the access token using a valid refresh token.
     */
    @PostMapping("/refresh-token")
    public Mono<ResponseEntity<TokenResponseDto>> refreshToken(@RequestBody RefreshTokenRequestDto request,
                                                               ServerHttpRequest httpRequest) {
        if (request == null || request.refreshToken() == null || request.refreshToken().isBlank()) {
            return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).build());
        }

        String ip = extractClientIp(httpRequest);
        String userAgent = httpRequest.getHeaders().getFirst("User-Agent");

        return tokenService.refreshToken(request.refreshToken(), ip, userAgent)
                .map(ResponseEntity::ok)
                .switchIfEmpty(Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()));
    }

    /**
     * Extracts the client's IP address from the HTTP request.
     * It first checks the "X-Forwarded-For" header for the original client IP,
     * and if not present, falls back to the remote address of the request.
     *
     * @param httpRequest the incoming HTTP request
     * @return the extracted client IP address as a String
     */
    private String extractClientIp(ServerHttpRequest httpRequest) {
        String forwardedFor = httpRequest.getHeaders().getFirst("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return httpRequest.getRemoteAddress() != null
                ? httpRequest.getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
    }
}

