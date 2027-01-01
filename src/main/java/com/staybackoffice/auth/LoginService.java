package com.staybackoffice.auth;

import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

	private final AdminUserMapper adminUserMapper;
	private final PasswordEncoder passwordEncoder;
	private final AccessTokenIssuer accessTokenIssuer;
	private final String dummyHash;

	public LoginService(AdminUserMapper adminUserMapper, PasswordEncoder passwordEncoder,
			AccessTokenIssuer accessTokenIssuer) {
		this.adminUserMapper = adminUserMapper;
		this.passwordEncoder = passwordEncoder;
		this.accessTokenIssuer = accessTokenIssuer;
		this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	public LoginResponse login(String loginId, String password) {
		if (loginId == null || password == null) {
			throw new LoginFailedException();
		}
		Optional<AdminUser> adminUser = adminUserMapper.findByLoginId(loginId);
		String passwordHash = adminUser.map(AdminUser::getPasswordHash).orElse(dummyHash);
		boolean passwordMatches = passwordEncoder.matches(password, passwordHash);
		if (adminUser.isEmpty() || !passwordMatches) {
			throw new LoginFailedException();
		}
		return accessTokenIssuer.issue(adminUser.get().getId());
	}

}
