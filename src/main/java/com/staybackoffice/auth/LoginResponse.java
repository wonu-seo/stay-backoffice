package com.staybackoffice.auth;

import org.jspecify.annotations.NonNull;

public record LoginResponse(String accessToken, long expiresIn) {

	@Override
	public @NonNull String toString() {
		return "LoginResponse[expiresIn=" + expiresIn + "]";
	}

}
