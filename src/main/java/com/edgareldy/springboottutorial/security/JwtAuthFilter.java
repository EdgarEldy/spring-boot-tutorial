package com.edgareldy.springboottutorial.security;

import com.edgareldy.springboottutorial.service.BlacklistedTokenService;
import io.jsonwebtoken.JwtException;
import org.springframework.dao.DataAccessException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads the {@code Authorization: Bearer <token>} header on every request,
 * validates the signature and expiry with {@link JwtService}, checks the
 * jti against {@link BlacklistedTokenService} (tokens invalidated on
 * logout), and, if valid, populates the {@code SecurityContext} so
 * downstream authorization checks see the caller as logged in. Runs once
 * per request, before Spring Security's own authorization filters.
 * <p>
 * @deprecated kept for readers who do not know OAuth2 Resource Server yet. It is no
 * longer the default: set {@code app.security.jwt-mode=filter} to use it. See
 * {@link JwtResourceServerConfig} for the standard replacement.
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@Deprecated
@Component
@ConditionalOnProperty(name = "app.security.jwt-mode", havingValue = "filter")
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final BlacklistedTokenService blacklistedTokenService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());
        try {
            // A refresh token is signed with the same key and lives much longer:
            // it is only meant to be exchanged, never to authenticate a request.
            if (jwtService.isRefreshToken(token)) {
                filterChain.doFilter(request, response);
                return;
            }
            String jti = jwtService.extractJti(token);
            if (blacklistedTokenService.isBlacklisted(jti)) {
                filterChain.doFilter(request, response);
                return;
            }
            String username = jwtService.extractUsername(token);
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                if (userDetails.isAccountNonLocked() && userDetails.isEnabled()) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (JwtException | IllegalArgumentException e) {
            // Malformed, expired, or tampered token: leave the SecurityContext empty.
        } catch (DataAccessException e) {
            // DB unavailable during blacklist check: fail closed with 503.
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
