package com.staybackoffice.booking;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

public record BookingSearchCondition(Long propertyId, @DateTimeFormat(iso = ISO.DATE) LocalDate checkInFrom,
		@DateTimeFormat(iso = ISO.DATE) LocalDate checkInTo, BookingStatus status) {

	BookingSearchCondition withPropertyId(Long newPropertyId) {
		return new BookingSearchCondition(newPropertyId, checkInFrom, checkInTo, status);
	}

	boolean hasReversedPeriod() {
		return checkInFrom != null && checkInTo != null && checkInFrom.isAfter(checkInTo);
	}

}
