package com.staybackoffice.property;

import java.time.Clock;
import java.time.LocalDateTime;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.common.NotFoundException;

import org.springframework.stereotype.Service;

@Service
public class RoomTypeService {

	private final PropertyMapper propertyMapper;
	private final RoomTypeMapper roomTypeMapper;
	private final Clock clock;

	public RoomTypeService(PropertyMapper propertyMapper, RoomTypeMapper roomTypeMapper, Clock clock) {
		this.propertyMapper = propertyMapper;
		this.roomTypeMapper = roomTypeMapper;
		this.clock = clock;
	}

	public long create(AdminPrincipal admin, long propertyId, String name, long price) {
		admin.requireAccessTo(propertyId);
		if (!propertyMapper.existsById(propertyId)) {
			throw new NotFoundException("property not found");
		}
		RoomType roomType = new RoomType(propertyId, name, price, LocalDateTime.now(clock));
		roomTypeMapper.insert(roomType);
		return roomType.getId();
	}

	public void update(AdminPrincipal admin, long roomTypeId, String name, long price) {
		requireAccessibleRoomType(admin, roomTypeId);
		roomTypeMapper.update(roomTypeId, name, price);
	}

	public RoomType getRoomType(long roomTypeId) {
		return roomTypeMapper.findById(roomTypeId)
			.orElseThrow(() -> new NotFoundException("room type not found"));
	}

	void requireAccessibleRoomType(AdminPrincipal admin, long roomTypeId) {
		admin.requireAccessTo(getRoomType(roomTypeId).getPropertyId());
	}

}
