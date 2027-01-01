package com.staybackoffice.auth;

import org.springframework.security.access.AccessDeniedException;

public record AdminPrincipal(long id, String loginId, AdminRole role, Long propertyId) {

	static AdminPrincipal from(AdminUser adminUser) {
		return new AdminPrincipal(adminUser.getId(), adminUser.getLoginId(), adminUser.getRole(),
				adminUser.getPropertyId());
	}

	public Long restrictToAccessible(Long requestedPropertyId) {
		if (role == AdminRole.OPERATOR) {
			return requestedPropertyId;
		}
		if (propertyId == null) {
			throw new AccessDeniedException("no property assigned");
		}
		if (requestedPropertyId != null) {
			requireAccessTo(requestedPropertyId);
		}
		return propertyId;
	}

	public void requireAccessTo(long targetPropertyId) {
		boolean allowed = switch (role) {
			case OPERATOR -> true;
			case PROPERTY_MANAGER -> propertyId != null && propertyId == targetPropertyId;
		};
		if (!allowed) {
			throw new AccessDeniedException("no access to property");
		}
	}

}
