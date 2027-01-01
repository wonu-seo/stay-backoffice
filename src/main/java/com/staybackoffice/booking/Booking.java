package com.staybackoffice.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Booking {

	private Long id;
	private String bookingNumber;
	private Long customerId;
	private Long propertyId;
	private Long roomTypeId;
	private String guestName;
	private LocalDate checkIn;
	private LocalDate checkOut;
	private BookingStatus status;
	private long amount;
	private LocalDateTime expiresAt;
	private LocalDateTime createdAt;

	private Booking() {
	}

	public Booking(String bookingNumber, Long customerId, long propertyId, long roomTypeId, String guestName,
			LocalDate checkIn, LocalDate checkOut, long amount, LocalDateTime expiresAt, LocalDateTime createdAt) {
		this.bookingNumber = bookingNumber;
		this.customerId = customerId;
		this.propertyId = propertyId;
		this.roomTypeId = roomTypeId;
		this.guestName = guestName;
		this.checkIn = checkIn;
		this.checkOut = checkOut;
		this.status = BookingStatus.PENDING;
		this.amount = amount;
		this.expiresAt = expiresAt;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public String getBookingNumber() {
		return bookingNumber;
	}

	public Long getCustomerId() {
		return customerId;
	}

	public Long getPropertyId() {
		return propertyId;
	}

	public Long getRoomTypeId() {
		return roomTypeId;
	}

	public String getGuestName() {
		return guestName;
	}

	public LocalDate getCheckIn() {
		return checkIn;
	}

	public LocalDate getCheckOut() {
		return checkOut;
	}

	public BookingStatus getStatus() {
		return status;
	}

	public long getAmount() {
		return amount;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

}
