package com.staybackoffice.booking;

import java.time.LocalDateTime;
import java.util.List;

import com.staybackoffice.property.RoomStockService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingExpiryService {

	private final BookingMapper bookingMapper;
	private final RoomStockService roomStockService;

	public BookingExpiryService(BookingMapper bookingMapper, RoomStockService roomStockService) {
		this.bookingMapper = bookingMapper;
		this.roomStockService = roomStockService;
	}

	@Transactional
	public int expire(LocalDateTime now) {
		List<Booking> bookings = bookingMapper.findPendingExpiredAt(now);
		for (Booking booking : bookings) {
			bookingMapper.updateStatus(booking.getId(), BookingStatus.EXPIRED);
			roomStockService.restore(booking.getRoomTypeId(), booking.getCheckIn(), booking.getCheckOut());
		}
		return bookings.size();
	}

}
