package com.staybackoffice.booking;

import java.time.Clock;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class BookingExpiryScheduler {

	private static final Logger log = LoggerFactory.getLogger(BookingExpiryScheduler.class);

	private final BookingExpiryService bookingExpiryService;
	private final Clock clock;

	public BookingExpiryScheduler(BookingExpiryService bookingExpiryService, Clock clock) {
		this.bookingExpiryService = bookingExpiryService;
		this.clock = clock;
	}

	@Scheduled(cron = "${booking.expiry-cron}")
	public void expire() {
		int count = bookingExpiryService.expire(LocalDateTime.now(clock));
		if (count > 0) {
			log.info("expired {} bookings", count);
		}
	}

}
