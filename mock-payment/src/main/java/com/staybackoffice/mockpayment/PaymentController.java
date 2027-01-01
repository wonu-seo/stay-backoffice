package com.staybackoffice.mockpayment;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
class PaymentController {

	private final PaymentStore paymentStore;

	private final FailureSimulator failureSimulator;

	PaymentController(PaymentStore paymentStore, FailureSimulator failureSimulator) {
		this.paymentStore = paymentStore;
		this.failureSimulator = failureSimulator;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Payment approve(@Valid @RequestBody ApprovalRequest request,
			@RequestHeader(name = "Idempotency-Key", required = false) @Size(min = 1, max = 100) String idempotencyKey,
			@RequestAttribute(ConnectionCloseValve.ATTRIBUTE) Runnable closeConnection) {
		return failureSimulator.approve(() -> paymentStore.approve(request, idempotencyKey), closeConnection);
	}

	@PostMapping("/{transactionId}/refund")
	Payment refund(@PathVariable String transactionId,
			@RequestAttribute(ConnectionCloseValve.ATTRIBUTE) Runnable closeConnection) {
		return failureSimulator.refund(() -> paymentStore.refund(transactionId), closeConnection);
	}

	@GetMapping
	List<Payment> findAll() {
		return paymentStore.findAll();
	}

}
