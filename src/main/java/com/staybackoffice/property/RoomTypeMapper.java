package com.staybackoffice.property;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RoomTypeMapper {

	void insert(RoomType roomType);

	Optional<RoomType> findById(long id);

	void update(@Param("id") long id, @Param("name") String name, @Param("price") long price);

}
