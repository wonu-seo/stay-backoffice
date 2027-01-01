package com.staybackoffice.booking;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

	private final BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	@PostMapping("/api/bookings")
	@ResponseStatus(HttpStatus.CREATED)
	public BookingResponse create(@Valid @RequestBody BookingRequest request) {
		return BookingResponse.from(bookingService.create(request.roomTypeId(), request.guestName(),
				request.checkIn(), request.checkOut()));
	}

	@GetMapping("/api/bookings/{bookingNumber}")
	public BookingDetailResponse get(@PathVariable String bookingNumber) {
		return BookingDetailResponse.from(bookingService.getBooking(bookingNumber));
	}

}
