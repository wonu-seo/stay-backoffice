package com.staybackoffice.booking;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.staybackoffice.common.InvalidRequestException;
import com.staybackoffice.common.NotFoundException;
import com.staybackoffice.property.RoomStockService;
import com.staybackoffice.property.RoomType;
import com.staybackoffice.property.RoomTypeService;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

	private static final Duration PAYMENT_TIME_LIMIT = Duration.ofMinutes(10);
	private static final int MAX_NIGHTS = 30;
	private static final int MAX_DAYS_AHEAD = 365;
	private static final int MAX_NUMBER_ATTEMPTS = 3;

	private final RoomTypeService roomTypeService;
	private final RoomStockService roomStockService;
	private final BookingMapper bookingMapper;
	private final BookingNumberGenerator bookingNumberGenerator;
	private final Clock clock;

	public BookingService(RoomTypeService roomTypeService, RoomStockService roomStockService,
			BookingMapper bookingMapper, BookingNumberGenerator bookingNumberGenerator, Clock clock) {
		this.roomTypeService = roomTypeService;
		this.roomStockService = roomStockService;
		this.bookingMapper = bookingMapper;
		this.bookingNumberGenerator = bookingNumberGenerator;
		this.clock = clock;
	}

	@Transactional
	public Booking create(long roomTypeId, String guestName, LocalDate checkIn, LocalDate checkOut) {
		LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
		requireValidPeriod(now.toLocalDate(), checkIn, checkOut);
		RoomType roomType = roomTypeService.getRoomType(roomTypeId);
		roomStockService.deduct(roomTypeId, checkIn, checkOut);
		long amount = roomType.getPrice() * ChronoUnit.DAYS.between(checkIn, checkOut);
		return insertWithUniqueNumber(roomType, guestName, checkIn, checkOut, amount, now);
	}

	public Booking getBooking(String bookingNumber) {
		return bookingMapper.findByBookingNumber(bookingNumber)
			.orElseThrow(() -> new NotFoundException("booking not found"));
	}

	private void requireValidPeriod(LocalDate today, LocalDate checkIn, LocalDate checkOut) {
		if (checkIn.isBefore(today) || checkIn.isAfter(today.plusDays(MAX_DAYS_AHEAD))
				|| !checkOut.isAfter(checkIn) || checkOut.isAfter(checkIn.plusDays(MAX_NIGHTS))) {
			throw new InvalidRequestException("invalid booking period");
		}
	}

	private Booking insertWithUniqueNumber(RoomType roomType, String guestName, LocalDate checkIn,
			LocalDate checkOut, long amount, LocalDateTime now) {
		for (int attempt = 1;; attempt++) {
			Booking booking = new Booking(bookingNumberGenerator.generate(now.toLocalDate()),
					roomType.getPropertyId(), roomType.getId(), guestName, checkIn, checkOut, amount,
					now.plus(PAYMENT_TIME_LIMIT), now);
			try {
				bookingMapper.insert(booking);
				return booking;
			}
			catch (DuplicateKeyException exception) {
				if (attempt == MAX_NUMBER_ATTEMPTS) {
					throw exception;
				}
			}
		}
	}

}
