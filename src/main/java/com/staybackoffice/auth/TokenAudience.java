package com.staybackoffice.auth;

import java.util.List;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

enum TokenAudience {

	ADMIN, CUSTOMER;

	void requireIn(Jwt jwt) {
		List<String> audience = jwt.getAudience();
		if (audience == null || !audience.contains(name())) {
			throw new InvalidBearerTokenException("token is not for this api");
		}
	}

}
