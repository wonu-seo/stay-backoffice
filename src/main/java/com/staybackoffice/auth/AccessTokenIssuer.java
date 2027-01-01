package com.staybackoffice.auth;

import java.time.Duration;
import java.time.Instant;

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

	public LoginResponse issue(long adminUserId) {
		Instant issuedAt = Instant.now();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(String.valueOf(adminUserId))
			.issuedAt(issuedAt)
			.expiresAt(issuedAt.plus(VALIDITY))
			.build();
		String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new LoginResponse(accessToken, VALIDITY.toSeconds());
	}

}
