package com.staybackoffice.mockpayment;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class PaymentStore {

	private final Map<String, Payment> payments = new ConcurrentHashMap<>();

	private final Map<String, Payment> approvalsByKey = new ConcurrentHashMap<>();

	Payment approve(ApprovalRequest request, String idempotencyKey) {
		if (idempotencyKey == null) {
			return save(request);
		}
		Payment payment = approvalsByKey.computeIfAbsent(idempotencyKey, key -> save(request));
		if (!payment.isFor(request)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT);
		}
		return payment;
	}

	Payment refund(String transactionId) {
		Payment approved = payments.get(transactionId);
		if (approved == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		Payment refunded = approved.refunded();
		if (approved.status() == PaymentStatus.REFUNDED || !payments.replace(transactionId, approved, refunded)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT);
		}
		return refunded;
	}

	List<Payment> findAll() {
		return payments.values().stream().sorted(Comparator.comparing(Payment::approvedAt)).toList();
	}

	private Payment save(ApprovalRequest request) {
		Payment payment = new Payment(UUID.randomUUID().toString(), request.bookingNumber(), request.amount(),
				PaymentStatus.APPROVED, Instant.now());
		payments.put(payment.transactionId(), payment);
		return payment;
	}

}
