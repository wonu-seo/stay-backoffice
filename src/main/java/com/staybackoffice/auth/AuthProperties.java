package com.staybackoffice.auth;

import java.nio.charset.StandardCharsets;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties("auth")
public record AuthProperties(String jwtSecret, String apiKey, String initialOperatorLoginId,
		String initialOperatorPassword, String initialCustomerLoginId, String initialCustomerPassword) {

	private static final int MIN_JWT_SECRET_BYTES = 32;

	public AuthProperties {
		if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
			throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
		}
		if (!StringUtils.hasText(apiKey)) {
			throw new IllegalArgumentException("API_KEY is required");
		}
	}

	@Override
	public @NonNull String toString() {
		return "AuthProperties[hidden]";
	}

}
