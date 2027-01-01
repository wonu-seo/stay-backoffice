package com.staybackoffice.booking;

import java.time.Clock;
import java.time.LocalDateTime;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.auth.ApiCaller;
import com.staybackoffice.common.ConflictException;
import com.staybackoffice.common.NotFoundException;
import com.staybackoffice.payment.PaymentService;
import com.staybackoffice.property.RoomStockService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingPaymentService {

	private final BookingMapper bookingMapper;
	private final PaymentService paymentService;
	private final RoomStockService roomStockService;
	private final Clock clock;

	public BookingPaymentService(BookingMapper bookingMapper, PaymentService paymentService,
			RoomStockService roomStockService, Clock clock) {
		this.bookingMapper = bookingMapper;
		this.paymentService = paymentService;
		this.roomStockService = roomStockService;
		this.clock = clock;
	}

	@Transactional
	public void pay(ApiCaller caller, String bookingNumber) {
		Booking booking = getBooking(bookingNumber);
		caller.requireAccessTo(booking.getCustomerId());
		if (booking.getStatus() != BookingStatus.PENDING
				|| !booking.getExpiresAt().isAfter(LocalDateTime.now(clock))) {
			throw new ConflictException("booking is not payable");
		}
		paymentService.approve(booking.getId(), bookingNumber, booking.getAmount());
		bookingMapper.updateStatus(booking.getId(), BookingStatus.CONFIRMED);
	}

	@Transactional
	public void cancel(ApiCaller caller, String bookingNumber) {
		Booking booking = getBooking(bookingNumber);
		caller.requireAccessTo(booking.getCustomerId());
		cancel(booking);
	}

	@Transactional
	public void cancel(AdminPrincipal admin, String bookingNumber) {
		Booking booking = getBooking(bookingNumber);
		admin.requireAccessTo(booking.getPropertyId());
		cancel(booking);
	}

	private void cancel(Booking booking) {
		if (booking.getStatus() != BookingStatus.CONFIRMED) {
			throw new ConflictException("booking is not cancelable");
		}
		paymentService.refundAll(booking.getId());
		bookingMapper.updateStatus(booking.getId(), BookingStatus.CANCELED);
		roomStockService.restore(booking.getRoomTypeId(), booking.getCheckIn(), booking.getCheckOut());
	}

	private Booking getBooking(String bookingNumber) {
		return bookingMapper.findByBookingNumber(bookingNumber)
			.orElseThrow(() -> new NotFoundException("booking not found"));
	}

}
