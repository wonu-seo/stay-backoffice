package com.staybackoffice.property;

import java.time.Clock;
import java.time.LocalDateTime;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.common.NotFoundException;

import org.springframework.stereotype.Service;

@Service
public class PropertyService {

	private final PropertyMapper propertyMapper;
	private final Clock clock;

	public PropertyService(PropertyMapper propertyMapper, Clock clock) {
		this.propertyMapper = propertyMapper;
		this.clock = clock;
	}

	public long create(String name) {
		Property property = new Property(name, LocalDateTime.now(clock));
		propertyMapper.insert(property);
		return property.getId();
	}

	public void rename(AdminPrincipal admin, long propertyId, String name) {
		admin.requireAccessTo(propertyId);
		if (propertyMapper.updateName(propertyId, name) == 0) {
			throw new NotFoundException("property not found");
		}
	}

}
