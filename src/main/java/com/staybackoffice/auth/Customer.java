package com.staybackoffice.auth;

public class Customer {

	private Long id;
	private String loginId;
	private String passwordHash;

	private Customer() {
	}

	public Customer(String loginId, String passwordHash) {
		this.loginId = loginId;
		this.passwordHash = passwordHash;
	}

	public Long getId() {
		return id;
	}

	public String getLoginId() {
		return loginId;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

}
