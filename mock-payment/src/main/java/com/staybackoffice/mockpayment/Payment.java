package com.staybackoffice.mockpayment;

import java.time.Instant;

record Payment(String transactionId, String bookingNumber, long amount, PaymentStatus status, Instant approvedAt) {

	boolean isFor(ApprovalRequest request) {
		return bookingNumber.equals(request.bookingNumber()) && amount == request.amount();
	}

	Payment refunded() {
		return new Payment(transactionId, bookingNumber, amount, PaymentStatus.REFUNDED, approvedAt);
	}

}
