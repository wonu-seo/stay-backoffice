package com.staybackoffice.auth;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class InitialOperatorCreator implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(InitialOperatorCreator.class);

	private final AdminUserMapper adminUserMapper;
	private final PasswordEncoder passwordEncoder;
	private final AuthProperties properties;

	public InitialOperatorCreator(AdminUserMapper adminUserMapper, PasswordEncoder passwordEncoder,
			AuthProperties properties) {
		this.adminUserMapper = adminUserMapper;
		this.passwordEncoder = passwordEncoder;
		this.properties = properties;
	}

	@Override
	public void run(@NonNull ApplicationArguments args) {
		if (adminUserMapper.existsByRole(AdminRole.OPERATOR)) {
			return;
		}
		String loginId = properties.initialOperatorLoginId();
		String password = properties.initialOperatorPassword();
		if (!StringUtils.hasText(loginId) || !StringUtils.hasText(password)) {
			throw new IllegalStateException(
					"INITIAL_OPERATOR_LOGIN_ID and INITIAL_OPERATOR_PASSWORD are required when no operator exists");
		}
		try {
			adminUserMapper.insert(new AdminUser(loginId, passwordEncoder.encode(password), AdminRole.OPERATOR, null));
			log.info("Initial operator created");
		}
		catch (DuplicateKeyException e) {
			if (!adminUserMapper.existsByRole(AdminRole.OPERATOR)) {
				throw e;
			}
		}
	}

}
