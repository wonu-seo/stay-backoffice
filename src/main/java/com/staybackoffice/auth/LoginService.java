package com.staybackoffice.auth;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

	private final AdminUserMapper adminUserMapper;
	private final CustomerMapper customerMapper;
	private final PasswordEncoder passwordEncoder;
	private final AccessTokenIssuer accessTokenIssuer;
	private final String dummyHash;

	public LoginService(AdminUserMapper adminUserMapper, CustomerMapper customerMapper,
			PasswordEncoder passwordEncoder, AccessTokenIssuer accessTokenIssuer) {
		this.adminUserMapper = adminUserMapper;
		this.customerMapper = customerMapper;
		this.passwordEncoder = passwordEncoder;
		this.accessTokenIssuer = accessTokenIssuer;
		this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	public LoginResponse loginAdmin(String loginId, String password) {
		AdminUser adminUser = authenticate(loginId, password, adminUserMapper::findByLoginId,
				AdminUser::getPasswordHash);
		return accessTokenIssuer.issueForAdmin(adminUser.getId());
	}

	public LoginResponse loginCustomer(String loginId, String password) {
		Customer customer = authenticate(loginId, password, customerMapper::findByLoginId,
				Customer::getPasswordHash);
		return accessTokenIssuer.issueForCustomer(customer.getId());
	}

	private <T> T authenticate(String loginId, String password, Function<String, Optional<T>> finder,
			Function<T, String> passwordHash) {
		if (loginId == null || password == null) {
			throw new LoginFailedException();
		}
		Optional<T> account = finder.apply(loginId);
		boolean passwordMatches = passwordEncoder.matches(password, account.map(passwordHash).orElse(dummyHash));
		if (account.isEmpty() || !passwordMatches) {
			throw new LoginFailedException();
		}
		return account.get();
	}

}
