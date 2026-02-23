package com.xiaomay.blog.content.security;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RolePermissionRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public RolePermissionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> findPermissionCodesByRole(String roleCode) {
        String sql = """
                SELECT rp.permission_code
                FROM sys_role_permission rp
                JOIN sys_role r ON r.code = rp.role_code
                JOIN sys_permission p ON p.code = rp.permission_code
                WHERE rp.role_code = :roleCode
                  AND r.status = 'ENABLED'
                  AND p.status = 'ENABLED'
                ORDER BY rp.permission_code
                """;
        return jdbcTemplate.query(
                sql,
                new MapSqlParameterSource("roleCode", roleCode),
                (rs, rowNum) -> rs.getString(1)
        );
    }
}
