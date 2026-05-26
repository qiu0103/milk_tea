package com.milktea.security;

import com.milktea.domain.Role;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    /** 创建 JwtAuthFilter 实例。 */
    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /** 处理JWT认证过滤器的 doFilterInternal 逻辑。 */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = header.substring(7);
        try {
            var claims = jwtService.parse(token);
            Long userId = Long.parseLong(claims.getSubject());
            String username = claims.get("username", String.class);
            /** 规范化角色claim。 */
            String roleStr = normalizeRoleClaim(claims.get("role", String.class));
            Role role = Role.valueOf(roleStr);
            Long branchId = null;
            Object rawBranch = claims.get("branchId");
            if (rawBranch instanceof Number n) {
                branchId = n.longValue();
            }
            /** 处理JWT认证过滤器的 UsernamePasswordAuthenticationToken 逻辑。 */
            var auth = new UsernamePasswordAuthenticationToken(
                    /** 处理JWT认证过滤器的 AuthUser 逻辑。 */
                    new AuthUser(userId, username, role, branchId),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
            );
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (Exception ignored) {
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request, response);
    }

    /** 兼容 JWT 仍为旧值 {@code ADMIN} 的令牌。 */
    private static String normalizeRoleClaim(String roleStr) {
        if (roleStr == null || roleStr.isBlank()) {
            return roleStr;
        }
        String t = roleStr.strip();
        if ("ADMIN".equals(t)) {
            return Role.ADMIN_HQ.name();
        }
        return t;
    }
}
