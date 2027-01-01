package com.staybackoffice.property;

import java.time.LocalDate;

public class RoomStock {

	private LocalDate stayDate;
	private int remainingQuantity;

	private RoomStock() {
	}

	public LocalDate getStayDate() {
		return stayDate;
	}

	public int getRemainingQuantity() {
		return remainingQuantity;
	}

}
