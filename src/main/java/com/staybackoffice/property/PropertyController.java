package com.staybackoffice.property;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.common.CreatedResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PropertyController {

	private final PropertyService propertyService;

	public PropertyController(PropertyService propertyService) {
		this.propertyService = propertyService;
	}

	@PostMapping("/admin/properties")
	@ResponseStatus(HttpStatus.CREATED)
	public CreatedResponse create(@Valid @RequestBody PropertyRequest request) {
		return new CreatedResponse(propertyService.create(request.name()));
	}

	@PutMapping("/admin/properties/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void rename(@AuthenticationPrincipal AdminPrincipal admin, @PathVariable long id,
			@Valid @RequestBody PropertyRequest request) {
		propertyService.rename(admin, id, request.name());
	}

}
