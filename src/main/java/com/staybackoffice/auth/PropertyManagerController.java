package com.staybackoffice.auth;

import com.staybackoffice.common.CreatedResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PropertyManagerController {

	private final PropertyManagerService propertyManagerService;

	public PropertyManagerController(PropertyManagerService propertyManagerService) {
		this.propertyManagerService = propertyManagerService;
	}

	@PostMapping("/admin/property-managers")
	@ResponseStatus(HttpStatus.CREATED)
	public CreatedResponse create(@Valid @RequestBody PropertyManagerRequest request) {
		return new CreatedResponse(
				propertyManagerService.create(request.loginId(), request.password(), request.propertyId()));
	}

}
