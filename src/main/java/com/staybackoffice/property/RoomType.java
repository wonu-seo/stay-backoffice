package com.staybackoffice.property;

import java.time.LocalDateTime;

public class RoomType {

	private Long id;
	private Long propertyId;
	private String name;
	private long price;
	private LocalDateTime createdAt;

	private RoomType() {
	}

	public RoomType(long propertyId, String name, long price, LocalDateTime createdAt) {
		this.propertyId = propertyId;
		this.name = name;
		this.price = price;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public Long getPropertyId() {
		return propertyId;
	}

	public String getName() {
		return name;
	}

	public long getPrice() {
		return price;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

}
