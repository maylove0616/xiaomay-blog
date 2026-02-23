package com.xiaomay.blog.auth.security;

import com.xiaomay.blog.auth.model.AuthUser;
import com.xiaomay.blog.auth.repository.RolePermissionRepository;
import com.xiaomay.blog.auth.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private final AuthService authService;
    private final RolePermissionRepository rolePermissionRepository;

    public BearerTokenAuthenticationFilter(AuthService authService, RolePermissionRepository rolePermissionRepository) {
        this.authService = authService;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = extractToken(request.getHeader("Authorization"));
        if (token != null && !token.isBlank() && SecurityContextHolder.getContext().getAuthentication() == null) {
            Optional<AuthUser> currentUser = authService.getCurrentUser(token);
            if (currentUser.isPresent()) {
                AuthUser user = currentUser.get();
                SecurityUserPrincipal principal = new SecurityUserPrincipal(user.userId(), user.username(), user.role());
                List<GrantedAuthority> authorities = buildAuthorities(user.role());
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        authorities
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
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

    private List<GrantedAuthority> buildAuthorities(String role) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        for (String permissionCode : rolePermissionRepository.findPermissionCodesByRole(role)) {
            authorities.add(new SimpleGrantedAuthority(permissionCode));
        }
        return authorities;
    }
}
