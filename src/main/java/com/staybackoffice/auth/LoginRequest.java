package com.staybackoffice.auth;

import org.jspecify.annotations.NonNull;

public record LoginRequest(String loginId, String password) {

	@Override
	public @NonNull String toString() {
		return "LoginRequest[loginId=" + loginId + "]";
	}

}
