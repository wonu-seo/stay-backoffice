package com.staybackoffice.property;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PropertyMapper {

	void insert(Property property);

	Optional<Property> findById(long id);

}
