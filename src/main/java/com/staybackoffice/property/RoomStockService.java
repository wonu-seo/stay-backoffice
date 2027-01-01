package com.staybackoffice.property;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.common.ConflictException;
import com.staybackoffice.common.InvalidRequestException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomStockService {

	private static final int MAX_DAYS_AHEAD = 365;

	private final RoomTypeService roomTypeService;
	private final RoomStockMapper roomStockMapper;
	private final Clock clock;

	public RoomStockService(RoomTypeService roomTypeService, RoomStockMapper roomStockMapper, Clock clock) {
		this.roomTypeService = roomTypeService;
		this.roomStockMapper = roomStockMapper;
		this.clock = clock;
	}

	@Transactional
	public void setTotalQuantity(AdminPrincipal admin, long roomTypeId, LocalDate startDate, LocalDate endDate,
			int totalQuantity) {
		requireValidPeriod(startDate, endDate);
		roomTypeService.requireAccessibleRoomType(admin, roomTypeId);
		List<LocalDate> stayDates = startDate.datesUntil(endDate.plusDays(1)).toList();
		roomStockMapper.upsertTotalQuantity(roomTypeId, stayDates, totalQuantity);
		if (roomStockMapper.existsNegativeRemaining(roomTypeId, startDate, endDate)) {
			throw new ConflictException("total quantity is less than booked quantity");
		}
	}

	public List<AvailableRoomType> findAvailable(LocalDate checkIn, LocalDate checkOut, int limit) {
		return roomStockMapper.findAvailable(checkIn, checkOut, ChronoUnit.DAYS.between(checkIn, checkOut), limit);
	}

	@Transactional
	public void deduct(long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
		List<RoomStock> stocks = roomStockMapper.findByStayPeriod(roomTypeId, checkIn, checkOut);
		if (stocks.size() != ChronoUnit.DAYS.between(checkIn, checkOut)
				|| stocks.stream().anyMatch(stock -> stock.getRemainingQuantity() <= 0)) {
			throw new ConflictException("not enough room stock");
		}
		for (RoomStock stock : stocks) {
			roomStockMapper.updateRemainingQuantity(roomTypeId, stock.getStayDate(),
					stock.getRemainingQuantity() - 1);
		}
	}

	@Transactional
	public void restore(long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
		roomStockMapper.increaseRemainingQuantity(roomTypeId, checkIn, checkOut);
	}

	private void requireValidPeriod(LocalDate startDate, LocalDate endDate) {
		LocalDate today = LocalDate.now(clock);
		if (startDate.isBefore(today) || endDate.isBefore(startDate)
				|| endDate.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
			throw new InvalidRequestException("invalid stock period");
		}
	}

}
