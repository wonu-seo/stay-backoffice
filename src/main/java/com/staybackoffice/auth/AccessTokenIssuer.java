package com.staybackoffice.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
public class AccessTokenIssuer {

	private static final Duration VALIDITY = Duration.ofMinutes(30);

	private final JwtEncoder jwtEncoder;

	public AccessTokenIssuer(JwtEncoder jwtEncoder) {
		this.jwtEncoder = jwtEncoder;
	}

	public LoginResponse issueForAdmin(long adminUserId) {
		return issue(adminUserId, TokenAudience.ADMIN);
	}

	public LoginResponse issueForCustomer(long customerId) {
		return issue(customerId, TokenAudience.CUSTOMER);
	}

	private LoginResponse issue(long id, TokenAudience audience) {
		Instant issuedAt = Instant.now();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(String.valueOf(id))
			.audience(List.of(audience.name()))
			.issuedAt(issuedAt)
			.expiresAt(issuedAt.plus(VALIDITY))
			.build();
		String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new LoginResponse(accessToken, VALIDITY.toSeconds());
	}

}
