package com.staybackoffice.auth;

import java.util.regex.Pattern;

import com.staybackoffice.common.ConflictException;
import com.staybackoffice.common.InvalidRequestException;
import com.staybackoffice.common.NotFoundException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PropertyManagerService {

	private static final Pattern PASSWORD_PATTERN = Pattern.compile("[!-~]{8,72}");

	private final AdminUserMapper adminUserMapper;
	private final PasswordEncoder passwordEncoder;

	public PropertyManagerService(AdminUserMapper adminUserMapper, PasswordEncoder passwordEncoder) {
		this.adminUserMapper = adminUserMapper;
		this.passwordEncoder = passwordEncoder;
	}

	public long create(String loginId, String password, long propertyId) {
		if (password == null || !PASSWORD_PATTERN.matcher(password).matches()) {
			throw new InvalidRequestException("invalid password format");
		}
		AdminUser manager = new AdminUser(loginId, passwordEncoder.encode(password), AdminRole.PROPERTY_MANAGER,
				propertyId);
		try {
			adminUserMapper.insert(manager);
		}
		catch (DuplicateKeyException e) {
			throw new ConflictException("login id already exists");
		}
		catch (DataIntegrityViolationException e) {
			throw new NotFoundException("property not found");
		}
		return manager.getId();
	}

}
