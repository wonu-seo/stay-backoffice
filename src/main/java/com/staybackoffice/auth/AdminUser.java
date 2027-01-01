package com.staybackoffice.auth;

public class AdminUser {

	private Long id;
	private String loginId;
	private String passwordHash;
	private AdminRole role;
	private Long propertyId;

	private AdminUser() {
	}

	public AdminUser(String loginId, String passwordHash, AdminRole role, Long propertyId) {
		this.loginId = loginId;
		this.passwordHash = passwordHash;
		this.role = role;
		this.propertyId = propertyId;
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

	public AdminRole getRole() {
		return role;
	}

	public Long getPropertyId() {
		return propertyId;
	}

}
