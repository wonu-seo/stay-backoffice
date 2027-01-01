package com.staybackoffice.payment;

public interface PaymentGateway {

	String approve(String bookingNumber, long amount);

	void refund(String transactionId);

}
