package com.edgareldy.springboottutorial.security;

import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Turns a verified token into the same authentication {@link JwtAuthFilter} builds:
 * the principal is the {@link UserDetails} loaded from the database, so role changes,
 * disabled and locked accounts apply immediately and controllers keep using
 * {@code @AuthenticationPrincipal UserDetails}.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@Component
@RequiredArgsConstructor
public class UserDetailsJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserDetailsService userDetailsService;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(jwt.getSubject());
        } catch (UsernameNotFoundException ex) {
            throw new InvalidBearerTokenException("Unknown account", ex);
        }
        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            throw new InvalidBearerTokenException("Account is not usable");
        }
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
}
