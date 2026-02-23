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
import com.xiaomay.blog.auth.model.AuthUser;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    void logout(String token, Long operatorId, String operatorUsername, String operatorRole);

    Optional<AuthUser> getCurrentUser(String token);

    AuthStatsResponse getStats();

    List<UserAdminResponse> listUsers(String keyword, String role, String status);

    PageResponse<UserAdminResponse> listUsersPage(String keyword, String role, String status, int page, int size);

    UserAdminResponse updateUserRole(Long id, String role, Long operatorId, String operatorUsername, String operatorRole);

    UserAdminResponse updateUserStatus(Long id, String status, Long operatorId, String operatorUsername, String operatorRole);

    UserProfileResponse getProfile(Long userId);

    UserProfileResponse updateProfile(Long userId, String nickname, String email, Long operatorId, String operatorUsername, String operatorRole);

    void changePassword(Long userId, String oldPassword, String newPassword, Long operatorId, String operatorUsername, String operatorRole);

    PageResponse<AuditLogResponse> listAuditLogs(
            String keyword,
            String action,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    );

    List<AuditLogResponse> exportAuditLogs(String keyword, String action, LocalDate startDate, LocalDate endDate, int limit);
}
