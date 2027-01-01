package com.staybackoffice.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingListItem(String bookingNumber, long propertyId, String propertyName, long roomTypeId,
		String roomTypeName, String guestName, LocalDate checkIn, LocalDate checkOut, BookingStatus status,
		long amount, LocalDateTime createdAt) {
}
