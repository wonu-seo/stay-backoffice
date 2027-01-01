package com.staybackoffice.mockpayment;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;

record FailureSettings(
		@DecimalMin("0.0") @DecimalMax("1.0") double delayRate,
		@PositiveOrZero @Max(60_000) long delayMillis,
		@DecimalMin("0.0") @DecimalMax("1.0") double errorRate,
		@DecimalMin("0.0") @DecimalMax("1.0") double responseLossRate,
		@DecimalMin("0.0") @DecimalMax("1.0") double duplicateRate,
		boolean down) {

	static final FailureSettings NONE = new FailureSettings(0, 0, 0, 0, 0, false);

}
