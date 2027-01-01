package com.staybackoffice.property;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RoomTypeRequest(@NotBlank @Size(max = 100) String name,
		@NotNull @Positive @Max(100_000_000) Long price) {
}
