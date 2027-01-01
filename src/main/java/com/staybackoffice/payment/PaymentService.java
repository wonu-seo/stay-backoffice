package com.staybackoffice.payment;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

	private final PaymentGateway paymentGateway;
	private final PaymentMapper paymentMapper;
	private final Clock clock;

	public PaymentService(PaymentGateway paymentGateway, PaymentMapper paymentMapper, Clock clock) {
		this.paymentGateway = paymentGateway;
		this.paymentMapper = paymentMapper;
		this.clock = clock;
	}

	@Transactional
	public void approve(long bookingId, String bookingNumber, long amount) {
		String transactionId = paymentGateway.approve(bookingNumber, amount);
		paymentMapper.insert(new Payment(bookingId, amount, transactionId, LocalDateTime.now(clock)));
	}

	@Transactional
	public void refundAll(long bookingId) {
		for (Payment payment : paymentMapper.findApprovedByBookingId(bookingId)) {
			paymentGateway.refund(payment.getTransactionId());
			paymentMapper.updateStatus(payment.getId(), PaymentStatus.REFUNDED);
		}
	}

}
