package com.staybackoffice.booking;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.auth.ApiCaller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingPaymentController {

	private final BookingPaymentService bookingPaymentService;

	public BookingPaymentController(BookingPaymentService bookingPaymentService) {
		this.bookingPaymentService = bookingPaymentService;
	}

	@PostMapping("/api/bookings/{bookingNumber}/payments")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void pay(@AuthenticationPrincipal ApiCaller caller, @PathVariable String bookingNumber) {
		bookingPaymentService.pay(caller, bookingNumber);
	}

	@PostMapping("/api/bookings/{bookingNumber}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancel(@AuthenticationPrincipal ApiCaller caller, @PathVariable String bookingNumber) {
		bookingPaymentService.cancel(caller, bookingNumber);
	}

	@PostMapping("/admin/bookings/{bookingNumber}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancelByAdmin(@AuthenticationPrincipal AdminPrincipal admin, @PathVariable String bookingNumber) {
		bookingPaymentService.cancel(admin, bookingNumber);
	}

}
