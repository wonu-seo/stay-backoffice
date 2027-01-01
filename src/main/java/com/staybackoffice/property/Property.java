package com.staybackoffice.property;

import java.time.LocalDateTime;

public class Property {

	private Long id;
	private String name;
	private LocalDateTime createdAt;

	private Property() {
	}

	public Property(String name, LocalDateTime createdAt) {
		this.name = name;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

}
