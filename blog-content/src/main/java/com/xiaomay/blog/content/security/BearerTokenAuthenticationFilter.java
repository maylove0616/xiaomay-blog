package com.xiaomay.blog.content.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String TOKEN_PREFIX = "blog:auth:token:";

    private final StringRedisTemplate stringRedisTemplate;
    private final RolePermissionRepository rolePermissionRepository;

    public BearerTokenAuthenticationFilter(
            StringRedisTemplate stringRedisTemplate,
            RolePermissionRepository rolePermissionRepository
    ) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = extractToken(request.getHeader("Authorization"));
        if (token != null && !token.isBlank() && SecurityContextHolder.getContext().getAuthentication() == null) {
            String raw = stringRedisTemplate.opsForValue().get(TOKEN_PREFIX + token);
            if (raw != null && !raw.isBlank()) {
                String[] parts = raw.split(":");
                if (parts.length == 3) {
                    try {
                        Long userId = Long.valueOf(parts[0]);
                        String username = parts[1];
                        String role = parts[2];
                        SecurityUserPrincipal principal = new SecurityUserPrincipal(userId, username, role);
                        List<GrantedAuthority> authorities = buildAuthorities(role);
                        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                principal,
                                null,
                                authorities
                        );
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    } catch (NumberFormatException ignored) {
                    }
                }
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
