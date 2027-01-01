package com.staybackoffice.auth;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustomerMapper {

	void insert(Customer customer);

	boolean existsById(long id);

	Optional<Customer> findByLoginId(String loginId);

}
