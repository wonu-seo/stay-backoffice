package com.staybackoffice.auth;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AuthPropertiesTest {

	@Test
	void rejectsShortJwtSecret() {
		assertThatThrownBy(() -> new AuthProperties("x".repeat(31), "api-key", null, null, null, null))
			.hasMessageContaining("JWT_SECRET");
	}

	@Test
	void rejectsBlankApiKey() {
		assertThatThrownBy(() -> new AuthProperties("x".repeat(32), " ", null, null, null, null))
			.hasMessageContaining("API_KEY");
	}

}
