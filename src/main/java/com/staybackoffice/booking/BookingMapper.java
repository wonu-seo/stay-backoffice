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

	List<Booking> findPendingExpiredAt(LocalDateTime now);

	void updateStatus(@Param("id") long id, @Param("status") BookingStatus status);

}
