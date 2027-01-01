package com.staybackoffice.property;

public record AvailableRoomType(long roomTypeId, String propertyName, String roomTypeName, long price,
		int remainingQuantity) {
}
