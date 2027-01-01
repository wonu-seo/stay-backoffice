package com.staybackoffice.booking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BookingMapper {

	void insert(Booking booking);

	Optional<Booking> findByBookingNumber(String bookingNumber);

	List<CustomerBooking> findByCustomerId(@Param("customerId") long customerId, @Param("limit") int limit);

	List<Booking> findPendingExpiredAt(LocalDateTime now);

	long countByCondition(@Param("condition") BookingSearchCondition condition);

	List<BookingListItem> findPageByCondition(@Param("condition") BookingSearchCondition condition,
			@Param("limit") int limit, @Param("offset") long offset);

	List<BookingListItem> findAllByCondition(@Param("condition") BookingSearchCondition condition);

	void updateStatus(@Param("id") long id, @Param("status") BookingStatus status);

}
