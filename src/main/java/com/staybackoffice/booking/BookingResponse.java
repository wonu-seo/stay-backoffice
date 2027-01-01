package com.staybackoffice.booking;

import java.time.LocalDateTime;

public record BookingResponse(String bookingNumber, BookingStatus status, long amount, LocalDateTime expiresAt) {

	static BookingResponse from(Booking booking) {
		return new BookingResponse(booking.getBookingNumber(), booking.getStatus(), booking.getAmount(),
				booking.getExpiresAt());
	}

}
