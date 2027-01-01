package com.staybackoffice.property;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RoomStockMapper {

	void upsertTotalQuantity(@Param("roomTypeId") long roomTypeId, @Param("stayDates") List<LocalDate> stayDates,
			@Param("totalQuantity") int totalQuantity);

	boolean existsNegativeRemaining(@Param("roomTypeId") long roomTypeId, @Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	List<RoomStock> findByStayPeriod(@Param("roomTypeId") long roomTypeId, @Param("checkIn") LocalDate checkIn,
			@Param("checkOut") LocalDate checkOut);

	List<AvailableRoomType> findAvailable(@Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
			@Param("nights") long nights, @Param("limit") int limit);

	void updateRemainingQuantity(@Param("roomTypeId") long roomTypeId, @Param("stayDate") LocalDate stayDate,
			@Param("remainingQuantity") int remainingQuantity);

	void increaseRemainingQuantity(@Param("roomTypeId") long roomTypeId, @Param("checkIn") LocalDate checkIn,
			@Param("checkOut") LocalDate checkOut);

}
