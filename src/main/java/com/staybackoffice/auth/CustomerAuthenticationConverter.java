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
public class CustomerAuthenticationConverter
		implements Converter<@NonNull Jwt, @NonNull AbstractAuthenticationToken> {

	static final String ROLE = "CUSTOMER";

	private final CustomerMapper customerMapper;

	public CustomerAuthenticationConverter(CustomerMapper customerMapper) {
		this.customerMapper = customerMapper;
	}

	@Override
	public @NonNull AbstractAuthenticationToken convert(@NonNull Jwt jwt) {
		TokenAudience.CUSTOMER.requireIn(jwt);
		ApiCaller caller = Optional.ofNullable(jwt.getSubject())
			.map(Long::parseLong)
			.filter(customerMapper::existsById)
			.map(ApiCaller::customer)
			.orElseThrow(() -> new InvalidBearerTokenException("unknown customer"));
		return UsernamePasswordAuthenticationToken.authenticated(caller, null,
				List.of(new SimpleGrantedAuthority("ROLE_" + ROLE)));
	}

}
