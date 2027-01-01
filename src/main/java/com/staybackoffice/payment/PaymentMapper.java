package com.staybackoffice.payment;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PaymentMapper {

	void insert(Payment payment);

	List<Payment> findApprovedByBookingId(long bookingId);

	void updateStatus(@Param("id") long id, @Param("status") PaymentStatus status);

}
