package com.xiaomay.blog.auth.api;

import com.xiaomay.blog.auth.api.dto.AuthStatsResponse;
import com.xiaomay.blog.auth.api.dto.AuditLogResponse;
import com.xiaomay.blog.auth.api.dto.ChangePasswordRequest;
import com.xiaomay.blog.auth.api.dto.LoginRequest;
import com.xiaomay.blog.auth.api.dto.LoginResponse;
import com.xiaomay.blog.auth.api.dto.PageResponse;
import com.xiaomay.blog.auth.api.dto.RegisterRequest;
import com.xiaomay.blog.auth.api.dto.RegisterResponse;
import com.xiaomay.blog.auth.api.dto.UpdateUserRoleRequest;
import com.xiaomay.blog.auth.api.dto.UpdateUserStatusRequest;
import com.xiaomay.blog.auth.api.dto.UpdateProfileRequest;
import com.xiaomay.blog.auth.api.dto.UserAdminResponse;
import com.xiaomay.blog.auth.api.dto.UserProfileResponse;
import com.xiaomay.blog.auth.model.AuthUser;
import com.xiaomay.blog.auth.security.SecurityUserPrincipal;
import com.xiaomay.blog.auth.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = extractToken(authorization);
        AuthUser user = authService.getCurrentUser(token).orElse(null);
        authService.logout(
                token,
                user == null ? null : user.userId(),
                user == null ? null : user.username(),
                user == null ? null : user.role()
        );
    }

    @GetMapping("/me")
    public AuthUser me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = extractToken(authorization);
        return authService.getCurrentUser(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalid or expired"));
    }

    @GetMapping("/stats")
    public AuthStatsResponse stats() {
        return authService.getStats();
    }

    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public UserProfileResponse profile(@AuthenticationPrincipal SecurityUserPrincipal principal) {
        return authService.getProfile(principal.userId());
    }

    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public UserProfileResponse updateProfile(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(
                principal.userId(),
                request.nickname(),
                request.email(),
                principal.userId(),
                principal.username(),
                principal.role()
        );
    }

    @PutMapping("/password")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(
                principal.userId(),
                request.oldPassword(),
                request.newPassword(),
                principal.userId(),
                principal.username(),
                principal.role()
        );
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('perm:user:manage')")
    public List<UserAdminResponse> listUsers(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "status", required = false) String status
    ) {
        return authService.listUsers(keyword, role, status);
    }

    @GetMapping("/users/page")
    @PreAuthorize("hasAuthority('perm:user:manage')")
    public PageResponse<UserAdminResponse> listUsersPage(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) int size
    ) {
        return authService.listUsersPage(keyword, role, status, page, size);
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasAuthority('perm:user:manage')")
    public UserAdminResponse updateRole(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return authService.updateUserRole(id, request.role(), principal.userId(), principal.username(), principal.role());
    }

    @PutMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('perm:user:manage')")
    public UserAdminResponse updateStatus(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return authService.updateUserStatus(id, request.status(), principal.userId(), principal.username(), principal.role());
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAuthority('perm:audit:view')")
    public PageResponse<AuditLogResponse> listAuditLogs(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) int size
    ) {
        return authService.listAuditLogs(keyword, action, startDate, endDate, page, size);
    }

    @GetMapping("/audit-logs/export")
    @PreAuthorize("hasAuthority('perm:audit:view')")
    public ResponseEntity<byte[]> exportAuditLogs(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "limit", defaultValue = "5000") @Min(1) int limit
    ) {
        List<AuditLogResponse> logs = authService.exportAuditLogs(keyword, action, startDate, endDate, limit);
        String csv = buildAuditCsv(logs);
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
        String filename = "audit-logs-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes);
    }

    private String extractToken(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return null;
        }
        if (authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        return authorization.trim();
    }

    private String buildAuditCsv(List<AuditLogResponse> logs) {
        StringBuilder sb = new StringBuilder();
        sb.append("createdAt,operatorId,operatorUsername,operatorRole,action,targetType,targetId,detail\n");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (AuditLogResponse item : logs) {
            sb.append(csv(item.createdAt() == null ? null : item.createdAt().format(formatter))).append(",");
            sb.append(csv(item.operatorId())).append(",");
            sb.append(csv(item.operatorUsername())).append(",");
            sb.append(csv(item.operatorRole())).append(",");
            sb.append(csv(item.action())).append(",");
            sb.append(csv(item.targetType())).append(",");
            sb.append(csv(item.targetId())).append(",");
            sb.append(csv(item.detail())).append("\n");
        }
        return sb.toString();
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }

}
