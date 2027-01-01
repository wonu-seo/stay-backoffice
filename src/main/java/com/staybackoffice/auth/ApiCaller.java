package com.staybackoffice.auth;

import org.springframework.security.access.AccessDeniedException;

public record ApiCaller(Long customerId) {

	public static ApiCaller system() {
		return new ApiCaller(null);
	}

	public static ApiCaller customer(long customerId) {
		return new ApiCaller(customerId);
	}

	public void requireAccessTo(Long ownerId) {
		if (customerId != null && !customerId.equals(ownerId)) {
			throw new AccessDeniedException("no access to booking");
		}
	}

}
