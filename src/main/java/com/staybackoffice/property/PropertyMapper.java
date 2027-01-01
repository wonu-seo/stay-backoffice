package com.staybackoffice.property;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PropertyMapper {

	void insert(Property property);

	Optional<Property> findById(long id);

	boolean existsById(long id);

	int updateName(@Param("id") long id, @Param("name") String name);

}
