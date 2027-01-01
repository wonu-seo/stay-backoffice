package com.staybackoffice.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CustomerBooking(String bookingNumber, String propertyName, String roomTypeName, String guestName,
		LocalDate checkIn, LocalDate checkOut, BookingStatus status, long amount, LocalDateTime expiresAt) {
}
