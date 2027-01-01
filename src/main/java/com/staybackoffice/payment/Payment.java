package com.staybackoffice.payment;

import java.time.LocalDateTime;

public class Payment {

	private Long id;
	private Long bookingId;
	private PaymentStatus status;
	private long amount;
	private String transactionId;
	private LocalDateTime createdAt;

	private Payment() {
	}

	public Payment(long bookingId, long amount, String transactionId, LocalDateTime createdAt) {
		this.bookingId = bookingId;
		this.status = PaymentStatus.APPROVED;
		this.amount = amount;
		this.transactionId = transactionId;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public Long getBookingId() {
		return bookingId;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public long getAmount() {
		return amount;
	}

	public String getTransactionId() {
		return transactionId;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

}
