package com.staybackoffice.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.jspecify.annotations.NonNull;

public record PropertyManagerRequest(@NotBlank @Size(max = 50) String loginId, String password,
		@NotNull Long propertyId) {

	@Override
	public @NonNull String toString() {
		return "PropertyManagerRequest[loginId=" + loginId + ", propertyId=" + propertyId + "]";
	}

}
