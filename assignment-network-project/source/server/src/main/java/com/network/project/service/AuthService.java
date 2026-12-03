package com.network.project.service;

import com.network.project.dto.AuthDto;
import com.network.project.entity.RefreshToken;
import com.network.project.entity.User;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.UnauthorizedException;
import com.network.project.repository.RefreshTokenRepository;
import com.network.project.repository.UserRepository;
import com.network.project.security.JwtTokenProvider;
import com.network.project.security.UserPrincipal;
import com.network.project.security.WebSocketChannelInterceptor;
import com.network.project.security.WebSocketPresenceEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final WebSocketPresenceEventListener presenceEventListener;

    @Value("${app.jwt.refresh-token-ttl-days:7}")
    private long refreshTokenTtlDays;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenProvider tokenProvider,
            WebSocketPresenceEventListener presenceEventListener
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.presenceEventListener = presenceEventListener;
    }

    @Transactional
    public AuthDto.UserResponse register(AuthDto.RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail().toLowerCase().trim())) {
            throw new BadRequestException("Email nay da duoc dang ky tren he thong");
        }

        User user = new User(
                request.getEmail().toLowerCase().trim(),
                passwordEncoder.encode(request.getPassword()),
                request.getFullName().trim(),
                request.getRole()
        );

        User savedUser = userRepository.save(user);
        return new AuthDto.UserResponse(savedUser.getId(), savedUser.getEmail(), savedUser.getFullName(), savedUser.getRole());
    }

    @Transactional
    public LoginResult login(AuthDto.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().toLowerCase().trim(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new UnauthorizedException("Nguoi dung khong ton tai"));

        // Chống đăng nhập đa thiết bị cho tài khoản STUDENT
        if (user.getRole() == com.network.project.entity.Role.STUDENT) {
            List<RefreshToken> activeTokens = refreshTokenRepository.findByUserIdAndRevokedFalse(user.getId());
            for (RefreshToken t : activeTokens) {
                t.setRevoked(true);
                refreshTokenRepository.save(t);
            }
            String newSessionId = UUID.randomUUID().toString();
            user.setActiveSessionId(newSessionId);
            user = userRepository.save(user);
            principal = UserPrincipal.create(user);

            presenceEventListener.sendForceLogout(
                    user.getEmail(),
                    newSessionId,
                    "Tài khoản học sinh của bạn vừa được đăng nhập trên một thiết bị khác."
            );
        }

        String accessToken = tokenProvider.generateToken(principal);

        // Sinh Refresh Token ngau nhien va luu bamm vao database
        String rawRefreshToken = UUID.randomUUID().toString();
        String hashedRefreshToken = hashSha256(rawRefreshToken);
        Instant expiry = Instant.now().plus(refreshTokenTtlDays, ChronoUnit.DAYS);

        RefreshToken refreshToken = new RefreshToken(user, hashedRefreshToken, expiry);
        refreshTokenRepository.save(refreshToken);

        ResponseCookie cookie = createRefreshTokenCookie(rawRefreshToken, refreshTokenTtlDays * 24 * 3600);

        AuthDto.UserResponse userResponse = new AuthDto.UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
        return new LoginResult(new AuthDto.LoginResponse(accessToken, userResponse), cookie);
    }

    @Transactional
    public RefreshResult refreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Khong tim thay refresh token");
        }

        String hashed = hashSha256(rawRefreshToken);
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(hashed)
                .orElseThrow(() -> new UnauthorizedException("Refresh token khong hop le"));

        if (storedToken.isRevoked() || storedToken.getExpiresAt().isBefore(Instant.now())) {
            // Grace period xu ly concurrency khi chuyen huong trang hoac nhieu request dong thoi
            if (storedToken.getReplacedByToken() != null) {
                RefreshToken replacement = refreshTokenRepository.findByTokenHash(storedToken.getReplacedByToken()).orElse(null);
                if (replacement != null && !replacement.isRevoked() && replacement.getExpiresAt().isAfter(Instant.now())) {
                    User user = replacement.getUser();
                    UserPrincipal principal = UserPrincipal.create(user);
                    String newAccessToken = tokenProvider.generateToken(principal);
                    AuthDto.UserResponse userResponse = new AuthDto.UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
                    return new RefreshResult(new AuthDto.LoginResponse(newAccessToken, userResponse), null);
                }
            }
            throw new UnauthorizedException("Refresh token da het han hoac bi thu hoi");
        }

        User user = storedToken.getUser();
        UserPrincipal principal = UserPrincipal.create(user);
        String newAccessToken = tokenProvider.generateToken(principal);

        // Xoay vong refresh token (Rotate token)
        storedToken.setRevoked(true);
        String newRawRefreshToken = UUID.randomUUID().toString();
        storedToken.setReplacedByToken(hashSha256(newRawRefreshToken));
        refreshTokenRepository.save(storedToken);

        RefreshToken newTokenEntity = new RefreshToken(
                user,
                hashSha256(newRawRefreshToken),
                Instant.now().plus(refreshTokenTtlDays, ChronoUnit.DAYS)
        );
        refreshTokenRepository.save(newTokenEntity);

        ResponseCookie newCookie = createRefreshTokenCookie(newRawRefreshToken, refreshTokenTtlDays * 24 * 3600);
        AuthDto.UserResponse userResponse = new AuthDto.UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());

        return new RefreshResult(new AuthDto.LoginResponse(newAccessToken, userResponse), newCookie);
    }

    @Transactional
    public ResponseCookie logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String hashed = hashSha256(rawRefreshToken);
            refreshTokenRepository.findByTokenHash(hashed).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
                List<RefreshToken> activeTokens = refreshTokenRepository.findByUserIdAndRevokedFalse(token.getUser().getId());
                for (RefreshToken t : activeTokens) {
                    t.setRevoked(true);
                    refreshTokenRepository.save(t);
                }
                Long userId = token.getUser().getId();
                User u = token.getUser();
                if (u.getRole() == com.network.project.entity.Role.STUDENT) {
                    u.setActiveSessionId(null);
                    userRepository.save(u);
                }
                WebSocketChannelInterceptor.forceOffline(userId);
                presenceEventListener.broadcastPresence(userId, false);
            });
        }
        return createRefreshTokenCookie("", 0);
    }

    @Transactional(readOnly = true)
    public boolean isUserOnline(Long userId) {
        return WebSocketChannelInterceptor.isUserOnline(userId);
    }

    @Transactional
    public void changePassword(User user, AuthDto.ChangePasswordRequest request) {
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Mat khau cu khong dung");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    private ResponseCookie createRefreshTokenCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from("refreshToken", value)
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path("/api/auth")
                .maxAge(maxAgeSeconds)
                .build();
    }

    private String hashSha256(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Loi thuat toan SHA-256", e);
        }
    }

    public record LoginResult(AuthDto.LoginResponse response, ResponseCookie cookie) {}
    public record RefreshResult(AuthDto.LoginResponse response, ResponseCookie cookie) {}
}
