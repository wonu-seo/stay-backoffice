package com.staybackoffice.auth;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

@Component
public class AdminAuthenticationConverter implements Converter<@NonNull Jwt, @NonNull AbstractAuthenticationToken> {

	private final AdminUserMapper adminUserMapper;

	public AdminAuthenticationConverter(AdminUserMapper adminUserMapper) {
		this.adminUserMapper = adminUserMapper;
	}

	@Override
	public @NonNull AbstractAuthenticationToken convert(@NonNull Jwt jwt) {
		TokenAudience.ADMIN.requireIn(jwt);
		AdminPrincipal principal = Optional.ofNullable(jwt.getSubject())
			.map(Long::parseLong)
			.flatMap(adminUserMapper::findById)
			.map(AdminPrincipal::from)
			.orElseThrow(() -> new InvalidBearerTokenException("unknown admin user"));
		return UsernamePasswordAuthenticationToken.authenticated(principal, null,
				List.of(new SimpleGrantedAuthority("ROLE_" + principal.role())));
	}

}
