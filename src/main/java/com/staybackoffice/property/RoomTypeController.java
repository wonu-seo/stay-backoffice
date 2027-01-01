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
public class RoomTypeController {

	private final RoomTypeService roomTypeService;
	private final RoomStockService roomStockService;

	public RoomTypeController(RoomTypeService roomTypeService, RoomStockService roomStockService) {
		this.roomTypeService = roomTypeService;
		this.roomStockService = roomStockService;
	}

	@PostMapping("/admin/properties/{propertyId}/room-types")
	@ResponseStatus(HttpStatus.CREATED)
	public CreatedResponse create(@AuthenticationPrincipal AdminPrincipal admin, @PathVariable long propertyId,
			@Valid @RequestBody RoomTypeRequest request) {
		return new CreatedResponse(roomTypeService.create(admin, propertyId, request.name(), request.price()));
	}

	@PutMapping("/admin/room-types/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void update(@AuthenticationPrincipal AdminPrincipal admin, @PathVariable long id,
			@Valid @RequestBody RoomTypeRequest request) {
		roomTypeService.update(admin, id, request.name(), request.price());
	}

	@PutMapping("/admin/room-types/{id}/stocks")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void setStocks(@AuthenticationPrincipal AdminPrincipal admin, @PathVariable long id,
			@Valid @RequestBody RoomStockRequest request) {
		roomStockService.setTotalQuantity(admin, id, request.startDate(), request.endDate(),
				request.totalQuantity());
	}

}
