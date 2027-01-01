package com.staybackoffice.booking;

import java.time.LocalDate;
import java.util.List;

import com.staybackoffice.auth.ApiCaller;
import com.staybackoffice.property.AvailableRoomType;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

	private final BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	@GetMapping("/api/room-types")
	public List<AvailableRoomType> findAvailable(@RequestParam LocalDate checkIn, @RequestParam LocalDate checkOut) {
		return bookingService.findAvailable(checkIn, checkOut);
	}

	@PostMapping("/api/bookings")
	@ResponseStatus(HttpStatus.CREATED)
	public BookingResponse create(@AuthenticationPrincipal ApiCaller caller,
			@Valid @RequestBody BookingRequest request) {
		return BookingResponse.from(bookingService.create(caller, request.roomTypeId(), request.guestName(),
				request.checkIn(), request.checkOut()));
	}

	@GetMapping("/api/bookings")
	public List<CustomerBooking> findMine(@AuthenticationPrincipal ApiCaller caller) {
		return bookingService.findByCustomer(caller.customerId());
	}

}
