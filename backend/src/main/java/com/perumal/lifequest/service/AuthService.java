package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.config.AppProperties;
import com.perumal.lifequest.dto.AuthDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {

    private final UserAccountRepository userRepository;
    private final PlayerProfileRepository profileRepository;
    private final CharacterAttributeRepository attributeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final LevelAndClassService levelAndClassService;
    private final AuditLogService auditLogService;

    public AuthService(UserAccountRepository userRepository,
                       PlayerProfileRepository profileRepository,
                       CharacterAttributeRepository attributeRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AppProperties properties,
                       LevelAndClassService levelAndClassService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.attributeRepository = attributeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.levelAndClassService = levelAndClassService;
        this.auditLogService = auditLogService;
    }

    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BusinessException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        Instant now = Instant.now();
        String refreshToken = jwtService.generateOpaqueToken();

        UserAccount user = new UserAccount();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("PLAYER");
        user.setRefreshTokenHash(jwtService.sha256(refreshToken));
        user.setRefreshTokenExpiresAt(now.plusMillis(properties.getJwt().getRefreshExpirationMs()));
        user.setOnboardingCompleted(false);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        UserAccount savedUser = userRepository.save(user);

        // Initialize Player Profile cleanly with 0 XP and UNKNOWN fields where unspecified
        PlayerProfile profile = new PlayerProfile();
        profile.setUserId(savedUser.getId());
        profile.setPlayerName(request.playerName().trim());
        profile.setEmail(normalizedEmail);
        profile.setPrimaryClass(Enums.PlayerClass.BALANCED_SPECIALIST);
        profile.setTotalXp(0L);
        levelAndClassService.recalculateLevel(profile);
        profile.setWeaknesses(List.of("All " + Enums.AttributeKey.values().length + " attributes are currently UNKNOWN pending baseline evidence."));
        profile.setAiRecommendations(List.of("Complete onboarding and submit practical evidence to calibrate your character."));
        profile.setCreatedAt(now);
        profile.setUpdatedAt(now);
        profileRepository.save(profile);

        // Initialize all Attributes as UNKNOWN (score = null, never auto-inflated)
        for (Enums.AttributeKey key : Enums.AttributeKey.values()) {
            CharacterAttribute attr = new CharacterAttribute();
            attr.setUserId(savedUser.getId());
            attr.setAttributeKey(key);
            attr.setDisplayName(key.getDisplayName());
            attr.setCurrentScore(null);
            attr.setStatus(Enums.AttributeStatus.UNKNOWN);
            attributeRepository.save(attr);
        }

        auditLogService.record(savedUser.getId(), "REGISTER", "users", savedUser.getId(),
                "Registered player account " + normalizedEmail);

        String accessToken = jwtService.generateAccessToken(savedUser.getId(), savedUser.getEmail(), savedUser.getRole());
        return new AuthDtos.AuthResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                profile.getPlayerName(),
                savedUser.isOnboardingCompleted(),
                accessToken,
                refreshToken,
                properties.getJwt().getAccessExpirationMs()
        );
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        UserAccount user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        Instant now = Instant.now();
        String refreshToken = jwtService.generateOpaqueToken();
        user.setRefreshTokenHash(jwtService.sha256(refreshToken));
        user.setRefreshTokenExpiresAt(now.plusMillis(properties.getJwt().getRefreshExpirationMs()));
        user.setUpdatedAt(now);
        userRepository.save(user);

        PlayerProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        auditLogService.record(user.getId(), "LOGIN", "users", user.getId(), "Successful login");
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthDtos.AuthResponse(
                user.getId(),
                user.getEmail(),
                profile.getPlayerName(),
                user.isOnboardingCompleted(),
                accessToken,
                refreshToken,
                properties.getJwt().getAccessExpirationMs()
        );
    }

    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String incomingHash = jwtService.sha256(request.refreshToken().trim());
        Instant now = Instant.now();

        List<UserAccount> matches = userRepository.findAll().stream()
                .filter(u -> incomingHash.equals(u.getRefreshTokenHash()))
                .toList();
        if (matches.isEmpty()) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        UserAccount user = matches.get(0);
        if (user.getRefreshTokenExpiresAt() == null || user.getRefreshTokenExpiresAt().isBefore(now)) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        String nextRefresh = jwtService.generateOpaqueToken();
        user.setRefreshTokenHash(jwtService.sha256(nextRefresh));
        user.setRefreshTokenExpiresAt(now.plusMillis(properties.getJwt().getRefreshExpirationMs()));
        user.setUpdatedAt(now);
        userRepository.save(user);

        PlayerProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthDtos.AuthResponse(
                user.getId(),
                user.getEmail(),
                profile.getPlayerName(),
                user.isOnboardingCompleted(),
                accessToken,
                nextRefresh,
                properties.getJwt().getAccessExpirationMs()
        );
    }

    public void logout(String userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setRefreshTokenHash(null);
            user.setRefreshTokenExpiresAt(null);
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
            auditLogService.record(userId, "LOGOUT", "users", userId, "User logged out and revoked refresh token");
        });
    }

    public Map<String, Object> forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "If an account exists for that email, a password reset token has been generated.");

        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            String rawToken = jwtService.generateOpaqueToken();
            user.setPasswordResetTokenHash(jwtService.sha256(rawToken));
            user.setPasswordResetExpiresAt(Instant.now().plusSeconds(1800));
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
            auditLogService.record(user.getId(), "PASSWORD_RESET_REQUEST", "users", user.getId(),
                    "Password reset token issued");
            if (properties.getSecurity().isDevReturnResetToken()) {
                result.put("resetTokenPreview", rawToken);
            }
        });
        return result;
    }

    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        String hash = jwtService.sha256(request.resetToken().trim());
        UserAccount user = userRepository.findByPasswordResetTokenHash(hash)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "Invalid or expired reset token"));

        if (user.getPasswordResetExpiresAt() == null || user.getPasswordResetExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Password reset token has expired");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordResetTokenHash(null);
        user.setPasswordResetExpiresAt(null);
        user.setRefreshTokenHash(null);
        user.setRefreshTokenExpiresAt(null);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        auditLogService.record(user.getId(), "PASSWORD_RESET", "users", user.getId(),
                "Password successfully reset and active sessions revoked");
    }
}
