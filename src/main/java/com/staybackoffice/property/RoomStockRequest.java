package com.staybackoffice.property;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record RoomStockRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate,
		@NotNull @PositiveOrZero @Max(1000) Integer totalQuantity) {
}
