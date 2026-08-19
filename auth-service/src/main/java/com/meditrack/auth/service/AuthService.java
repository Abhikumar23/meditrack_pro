package com.meditrack.auth.service;

import com.meditrack.auth.dto.AuthDto;
import com.meditrack.auth.entity.User;
import com.meditrack.auth.repository.UserRepository;
import com.meditrack.auth.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String TOKEN_BLACKLIST_PREFIX = "blacklist:";
    private static final String REFRESH_TOKEN_PREFIX = "refresh:";

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            AuthenticationManager authenticationManager,
            @Qualifier("redisTemplate") RedisTemplate<String, String> redisTemplate
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {

            throw new IllegalArgumentException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .enabled(true)
                .build();

        User savedUser = userRepository.save(user);

        log.info("New user registered: {} with role: {}", savedUser.getEmail(), savedUser.getRole());

        return generateAuthResponse(savedUser);
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {

        authenticationManager.authenticate(

                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        log.info("User logged in: {}", user.getEmail());

        return generateAuthResponse(user);
    }

    public AuthDto.AuthResponse refreshToken(AuthDto.RefreshTokenRequest request) {

        String refreshToken = request.getRefreshToken();

        if (!jwtUtil.isTokenValid(refreshToken)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String email = jwtUtil.extractUsername(refreshToken);

        // Check if refresh token exists in Redis
        String storedToken = redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + email);

        if (!refreshToken.equals(storedToken)) {
            throw new IllegalArgumentException("Refresh token expired or invalidated");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return generateAuthResponse(user);
    }

    public void logout(String token, String email) {
        // Add token to blacklist in Redis (expires with token)
        redisTemplate.opsForValue().set(TOKEN_BLACKLIST_PREFIX + token, "true", 24, TimeUnit.HOURS);
        // Remove refresh token
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + email);
        log.info("User logged out: {}", email);
    }

    private AuthDto.AuthResponse generateAuthResponse(User user) {

        String accessToken = jwtUtil.generateAccessToken(user);
        
        String refreshToken = jwtUtil.generateRefreshToken(user);

        // Store refresh token in Redis with 7 days expiry
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + user.getEmail(),
                refreshToken,
                7, TimeUnit.DAYS
        );

        return AuthDto.AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .email(user.getEmail())
                .role(user.getRole().name())
                .fullName(user.getFullName())
                .build();
    }
}
