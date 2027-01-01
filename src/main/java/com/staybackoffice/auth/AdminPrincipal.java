package com.staybackoffice.auth;

public record AdminPrincipal(long id, String loginId, AdminRole role, Long propertyId) {

	static AdminPrincipal from(AdminUser adminUser) {
		return new AdminPrincipal(adminUser.getId(), adminUser.getLoginId(), adminUser.getRole(),
				adminUser.getPropertyId());
	}

}
