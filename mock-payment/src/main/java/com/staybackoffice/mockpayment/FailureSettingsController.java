package com.staybackoffice.mockpayment;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/settings")
class FailureSettingsController {

	private final FailureSimulator failureSimulator;

	FailureSettingsController(FailureSimulator failureSimulator) {
		this.failureSimulator = failureSimulator;
	}

	@GetMapping
	FailureSettings get() {
		return failureSimulator.settings();
	}

	@PutMapping
	FailureSettings change(@Valid @RequestBody FailureSettings settings) {
		failureSimulator.change(settings);
		return settings;
	}

}
