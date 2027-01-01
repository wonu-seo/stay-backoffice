package com.staybackoffice.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingDetailResponse(String bookingNumber, long roomTypeId, String guestName, LocalDate checkIn,
		LocalDate checkOut, BookingStatus status, long amount, LocalDateTime expiresAt) {

	static BookingDetailResponse from(Booking booking) {
		return new BookingDetailResponse(booking.getBookingNumber(), booking.getRoomTypeId(),
				booking.getGuestName(), booking.getCheckIn(), booking.getCheckOut(), booking.getStatus(),
				booking.getAmount(), booking.getExpiresAt());
	}

}
