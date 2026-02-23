package com.xiaomay.blog.auth.service;

import com.xiaomay.blog.auth.api.dto.AuthStatsResponse;
import com.xiaomay.blog.auth.api.dto.AuditLogResponse;
import com.xiaomay.blog.auth.api.dto.LoginRequest;
import com.xiaomay.blog.auth.api.dto.LoginResponse;
import com.xiaomay.blog.auth.api.dto.PageResponse;
import com.xiaomay.blog.auth.api.dto.RegisterRequest;
import com.xiaomay.blog.auth.api.dto.RegisterResponse;
import com.xiaomay.blog.auth.api.dto.UserAdminResponse;
import com.xiaomay.blog.auth.api.dto.UserProfileResponse;
import com.xiaomay.blog.auth.model.AuditLog;
import com.xiaomay.blog.auth.model.AuthUser;
import com.xiaomay.blog.auth.model.AuthUserEntity;
import com.xiaomay.blog.auth.repository.AuditLogRepository;
import com.xiaomay.blog.auth.repository.AuthUserRepository;
import com.xiaomay.blog.auth.repository.RolePermissionRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Duration TOKEN_TTL = Duration.ofHours(2);
    private static final Duration DAILY_LOGIN_TTL = Duration.ofDays(2);
    private static final String TOKEN_PREFIX = "blog:auth:token:";
    private static final String DAILY_LOGIN_PREFIX = "blog:auth:daily-login:";

    private final StringRedisTemplate stringRedisTemplate;
    private final AuthUserRepository authUserRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final AuditLogRepository auditLogRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(
            StringRedisTemplate stringRedisTemplate,
            AuthUserRepository authUserRepository,
            RolePermissionRepository rolePermissionRepository,
            AuditLogRepository auditLogRepository
    ) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.authUserRepository = authUserRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public RegisterResponse register(RegisterRequest request) {
        if (authUserRepository.findByUsername(request.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        if (request.email() != null && !request.email().isBlank() && authUserRepository.findByEmail(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        AuthUserEntity createdUser = authUserRepository.create(
                request.username(),
                passwordHash,
                request.nickname(),
                request.email(),
                "USER",
                "ENABLED"
        );
        recordAudit(
                createdUser.id(),
                createdUser.username(),
                createdUser.role(),
                "USER_REGISTER",
                "USER",
                String.valueOf(createdUser.id()),
                "用户注册"
        );
        return new RegisterResponse(
                createdUser.id(),
                createdUser.username(),
                createdUser.nickname(),
                createdUser.email(),
                createdUser.role()
        );
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        AuthUserEntity user = authUserRepository.findByUsername(request.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        if (!"ENABLED".equals(user.status())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is disabled");
        }

        if (!passwordEncoder.matches(request.password(), user.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        String redisKey = buildTokenKey(token);
        String redisValue = user.id() + ":" + user.username() + ":" + user.role();
        stringRedisTemplate.opsForValue().set(redisKey, redisValue, TOKEN_TTL);
        recordDailyLogin(user.id());
        recordAudit(
                user.id(),
                user.username(),
                user.role(),
                "USER_LOGIN",
                "USER",
                String.valueOf(user.id()),
                "用户登录"
        );

        List<String> permissions = rolePermissionRepository.findPermissionCodesByRole(user.role());
        return new LoginResponse(token, TOKEN_TTL.toSeconds(), user.id(), user.username(), user.role(), permissions);
    }

    @Override
    public void logout(String token, Long operatorId, String operatorUsername, String operatorRole) {
        if (token == null || token.isBlank()) {
            return;
        }
        stringRedisTemplate.delete(buildTokenKey(token));
        recordAudit(
                operatorId,
                operatorUsername,
                operatorRole,
                "USER_LOGOUT",
                "USER",
                operatorId == null ? null : String.valueOf(operatorId),
                "用户退出登录"
        );
    }

    @Override
    public Optional<AuthUser> getCurrentUser(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        String value = stringRedisTemplate.opsForValue().get(buildTokenKey(token));
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        String[] parts = value.split(":");
        if (parts.length != 3) {
            return Optional.empty();
        }

        String role = parts[2];
        List<String> permissions = rolePermissionRepository.findPermissionCodesByRole(role);
        return Optional.of(new AuthUser(Long.valueOf(parts[0]), parts[1], role, permissions));
    }

    @Override
    public AuthStatsResponse getStats() {
        long totalUsers = authUserRepository.countUsers();
        Long todayLoginUsers = stringRedisTemplate.opsForSet().size(buildDailyLoginKey(LocalDate.now()));
        return new AuthStatsResponse(totalUsers, todayLoginUsers == null ? 0L : todayLoginUsers);
    }

    @Override
    public List<UserAdminResponse> listUsers(String keyword, String role, String status) {
        return authUserRepository.findUsers(keyword, role, status)
                .stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Override
    public PageResponse<UserAdminResponse> listUsersPage(String keyword, String role, String status, int page, int size) {
        if (page <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be > 0");
        }
        if (size <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size must be > 0");
        }
        int offset = (page - 1) * size;
        List<UserAdminResponse> items = authUserRepository.findUsersPage(keyword, role, status, offset, size)
                .stream()
                .map(this::toAdminResponse)
                .toList();
        long total = authUserRepository.countUsers(keyword, role, status);
        return new PageResponse<>(items, total, page, size);
    }

    @Override
    public UserAdminResponse updateUserRole(Long id, String role, Long operatorId, String operatorUsername, String operatorRole) {
        String normalizedRole = normalizeRole(role);
        AuthUserEntity user = authUserRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + id));
        String oldRole = user.role();
        if ("ADMIN".equals(user.role()) && !"ADMIN".equals(normalizedRole) && authUserRepository.countUsersByRole("ADMIN") <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one ADMIN user is required");
        }
        authUserRepository.updateRole(id, normalizedRole);
        revokeUserTokens(id);
        recordAudit(
                operatorId,
                operatorUsername,
                operatorRole,
                "USER_ROLE_UPDATE",
                "USER",
                String.valueOf(id),
                "角色由 " + oldRole + " 改为 " + normalizedRole
        );
        return authUserRepository.findById(id).map(this::toAdminResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + id));
    }

    @Override
    public UserAdminResponse updateUserStatus(Long id, String status, Long operatorId, String operatorUsername, String operatorRole) {
        String normalizedStatus = normalizeStatus(status);
        AuthUserEntity user = authUserRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + id));
        String oldStatus = user.status();
        authUserRepository.updateStatus(id, normalizedStatus);
        revokeUserTokens(id);
        recordAudit(
                operatorId,
                operatorUsername,
                operatorRole,
                "USER_STATUS_UPDATE",
                "USER",
                String.valueOf(id),
                "状态由 " + oldStatus + " 改为 " + normalizedStatus
        );
        return authUserRepository.findById(id).map(this::toAdminResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + id));
    }

    @Override
    public UserProfileResponse getProfile(Long userId) {
        AuthUserEntity entity = authUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        return toProfileResponse(entity);
    }

    @Override
    public UserProfileResponse updateProfile(Long userId, String nickname, String email, Long operatorId, String operatorUsername, String operatorRole) {
        AuthUserEntity current = authUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));

        String normalizedNickname = normalizeNullable(nickname);
        String normalizedEmail = normalizeNullable(email);
        if (normalizedEmail != null) {
            authUserRepository.findByEmail(normalizedEmail).ifPresent(existing -> {
                if (!existing.id().equals(userId)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
                }
            });
        }

        boolean updated = authUserRepository.updateProfile(userId, normalizedNickname, normalizedEmail);
        if (!updated) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId);
        }
        AuthUserEntity latest = authUserRepository.findById(userId).orElse(current);
        recordAudit(
                operatorId,
                operatorUsername,
                operatorRole,
                "USER_PROFILE_UPDATE",
                "USER",
                String.valueOf(userId),
                "更新个人资料"
        );
        return toProfileResponse(latest);
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword, Long operatorId, String operatorUsername, String operatorRole) {
        AuthUserEntity current = authUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));

        if (!passwordEncoder.matches(oldPassword, current.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Old password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, current.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different from old password");
        }

        String newPasswordHash = passwordEncoder.encode(newPassword);
        boolean updated = authUserRepository.updatePassword(userId, newPasswordHash);
        if (!updated) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId);
        }
        revokeUserTokens(userId);
        recordAudit(
                operatorId,
                operatorUsername,
                operatorRole,
                "USER_PASSWORD_CHANGE",
                "USER",
                String.valueOf(userId),
                "修改登录密码"
        );
    }

    @Override
    public PageResponse<AuditLogResponse> listAuditLogs(
            String keyword,
            String action,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        if (page <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be > 0");
        }
        if (size <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size must be > 0");
        }
        validateDateRange(startDate, endDate);
        int offset = (page - 1) * size;
        List<AuditLogResponse> items = auditLogRepository.findPage(keyword, action, startDate, endDate, offset, size).stream()
                .map(this::toAuditResponse)
                .toList();
        long total = auditLogRepository.count(keyword, action, startDate, endDate);
        return new PageResponse<>(items, total, page, size);
    }

    @Override
    public List<AuditLogResponse> exportAuditLogs(String keyword, String action, LocalDate startDate, LocalDate endDate, int limit) {
        if (limit <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be > 0");
        }
        if (limit > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be <= 10000");
        }
        validateDateRange(startDate, endDate);
        return auditLogRepository.findForExport(keyword, action, startDate, endDate, limit).stream()
                .map(this::toAuditResponse)
                .toList();
    }

    private String buildTokenKey(String token) {
        return TOKEN_PREFIX + token;
    }

    private void recordDailyLogin(Long userId) {
        String key = buildDailyLoginKey(LocalDate.now());
        stringRedisTemplate.opsForSet().add(key, String.valueOf(userId));
        stringRedisTemplate.expire(key, DAILY_LOGIN_TTL);
    }

    private String buildDailyLoginKey(LocalDate date) {
        return DAILY_LOGIN_PREFIX + date;
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "role must not be blank");
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (!rolePermissionRepository.roleExistsAndEnabled(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "role not exists or disabled: " + normalized);
        }
        return normalized;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must not be blank");
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!"ENABLED".equals(normalized) && !"DISABLED".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be ENABLED or DISABLED");
        }
        return normalized;
    }

    private String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private void revokeUserTokens(Long userId) {
        var keys = stringRedisTemplate.keys(TOKEN_PREFIX + "*");
        if (keys == null || keys.isEmpty()) {
            return;
        }
        for (String key : keys) {
            String value = stringRedisTemplate.opsForValue().get(key);
            if (value == null || value.isBlank()) {
                continue;
            }
            String[] parts = value.split(":");
            if (parts.length != 3) {
                continue;
            }
            try {
                if (userId.equals(Long.valueOf(parts[0]))) {
                    stringRedisTemplate.delete(key);
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void recordAudit(
            Long operatorId,
            String operatorUsername,
            String operatorRole,
            String action,
            String targetType,
            String targetId,
            String detail
    ) {
        try {
            auditLogRepository.create(operatorId, operatorUsername, operatorRole, action, targetType, targetId, detail);
        } catch (Exception ignored) {
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endDate must be >= startDate");
        }
    }

    private AuditLogResponse toAuditResponse(AuditLog item) {
        return new AuditLogResponse(
                item.operatorId(),
                item.operatorUsername(),
                item.operatorRole(),
                item.action(),
                item.targetType(),
                item.targetId(),
                item.detail(),
                item.createdAt()
        );
    }

    private UserAdminResponse toAdminResponse(AuthUserEntity entity) {
        return new UserAdminResponse(
                entity.id(),
                entity.username(),
                entity.nickname(),
                entity.email(),
                entity.role(),
                entity.status(),
                entity.createdAt(),
                entity.updatedAt()
        );
    }

    private UserProfileResponse toProfileResponse(AuthUserEntity entity) {
        return new UserProfileResponse(
                entity.id(),
                entity.username(),
                entity.nickname(),
                entity.email(),
                entity.role(),
                entity.status(),
                entity.createdAt()
        );
    }
}
