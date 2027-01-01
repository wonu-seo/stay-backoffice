package com.staybackoffice.booking;

import com.staybackoffice.auth.AdminPrincipal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingSearchController {

	private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

	private final BookingSearchService bookingSearchService;

	public BookingSearchController(BookingSearchService bookingSearchService) {
		this.bookingSearchService = bookingSearchService;
	}

	@GetMapping("/admin/bookings")
	public BookingPage search(@AuthenticationPrincipal AdminPrincipal admin, BookingSearchCondition condition,
			@RequestParam(defaultValue = "1") @Min(1) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return bookingSearchService.search(admin, condition, page, size);
	}

	@GetMapping("/admin/bookings/download")
	public ResponseEntity<byte[]> download(@AuthenticationPrincipal AdminPrincipal admin,
			BookingSearchCondition condition) {
		byte[] excel = bookingSearchService.createExcel(admin, condition);
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_TYPE, XLSX)
			.header(HttpHeaders.CONTENT_DISPOSITION,
					ContentDisposition.attachment().filename("bookings.xlsx").build().toString())
			.body(excel);
	}

}
