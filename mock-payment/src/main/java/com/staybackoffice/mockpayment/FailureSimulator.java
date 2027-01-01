package com.staybackoffice.mockpayment;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class FailureSimulator {

	private volatile FailureSettings settings = FailureSettings.NONE;

	FailureSettings settings() {
		return settings;
	}

	void change(FailureSettings settings) {
		this.settings = settings;
	}

	Payment approve(Supplier<Payment> approval, Runnable closeConnection) {
		FailureSettings current = settings;
		failBeforeProcessing(current);
		Payment payment = approval.get();
		if (occurs(current.duplicateRate())) {
			approval.get();
		}
		loseResponse(current, closeConnection);
		return payment;
	}

	Payment refund(Supplier<Payment> refund, Runnable closeConnection) {
		FailureSettings current = settings;
		failBeforeProcessing(current);
		Payment payment = refund.get();
		loseResponse(current, closeConnection);
		return payment;
	}

	private void failBeforeProcessing(FailureSettings current) {
		if (current.down()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
		}
		if (occurs(current.delayRate())) {
			sleep(current.delayMillis());
		}
		if (occurs(current.errorRate())) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private void loseResponse(FailureSettings current, Runnable closeConnection) {
		if (occurs(current.responseLossRate())) {
			closeConnection.run();
		}
	}

	private boolean occurs(double rate) {
		return ThreadLocalRandom.current().nextDouble() < rate;
	}

	private void sleep(long millis) {
		try {
			Thread.sleep(millis);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
		}
	}

}
