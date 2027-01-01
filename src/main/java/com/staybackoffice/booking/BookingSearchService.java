package com.staybackoffice.booking;

import java.util.List;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.common.InvalidRequestException;

import org.springframework.stereotype.Service;

@Service
public class BookingSearchService {

	private final BookingMapper bookingMapper;
	private final BookingExcelWriter bookingExcelWriter;

	public BookingSearchService(BookingMapper bookingMapper, BookingExcelWriter bookingExcelWriter) {
		this.bookingMapper = bookingMapper;
		this.bookingExcelWriter = bookingExcelWriter;
	}

	public BookingPage search(AdminPrincipal admin, BookingSearchCondition requested, int page, int size) {
		BookingSearchCondition condition = toAccessibleCondition(admin, requested);
		long totalCount = bookingMapper.countByCondition(condition);
		List<BookingListItem> items = bookingMapper.findPageByCondition(condition, size, (page - 1L) * size);
		return new BookingPage(items, page, size, totalCount);
	}

	public byte[] createExcel(AdminPrincipal admin, BookingSearchCondition requested) {
		BookingSearchCondition condition = toAccessibleCondition(admin, requested);
		if (bookingMapper.countByCondition(condition) > BookingExcelWriter.MAX_BOOKINGS) {
			throw new InvalidRequestException("too many bookings to download");
		}
		return bookingExcelWriter.write(bookingMapper.findAllByCondition(condition));
	}

	private BookingSearchCondition toAccessibleCondition(AdminPrincipal admin, BookingSearchCondition requested) {
		if (requested.hasReversedPeriod()) {
			throw new InvalidRequestException("invalid search period");
		}
		return requested.withPropertyId(admin.restrictToAccessible(requested.propertyId()));
	}

}
