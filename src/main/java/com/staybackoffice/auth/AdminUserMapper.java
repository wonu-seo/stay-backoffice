package com.staybackoffice.auth;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AdminUserMapper {

	void insert(AdminUser adminUser);

	Optional<AdminUser> findById(long id);

	Optional<AdminUser> findByLoginId(String loginId);

	boolean existsByRole(AdminRole role);

}
