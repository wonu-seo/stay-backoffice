package com.staybackoffice.booking;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingRequest(@NotNull Long roomTypeId, @NotBlank @Size(max = 100) String guestName,
		@NotNull LocalDate checkIn, @NotNull LocalDate checkOut) {
}
