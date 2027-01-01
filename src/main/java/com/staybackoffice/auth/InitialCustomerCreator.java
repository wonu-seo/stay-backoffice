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
public class InitialCustomerCreator implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(InitialCustomerCreator.class);

	private final CustomerMapper customerMapper;
	private final PasswordEncoder passwordEncoder;
	private final AuthProperties properties;

	public InitialCustomerCreator(CustomerMapper customerMapper, PasswordEncoder passwordEncoder,
			AuthProperties properties) {
		this.customerMapper = customerMapper;
		this.passwordEncoder = passwordEncoder;
		this.properties = properties;
	}

	@Override
	public void run(@NonNull ApplicationArguments args) {
		String loginId = properties.initialCustomerLoginId();
		String password = properties.initialCustomerPassword();
		if (!StringUtils.hasText(loginId) || !StringUtils.hasText(password)) {
			log.info("No initial customer configured");
			return;
		}
		if (customerMapper.findByLoginId(loginId).isPresent()) {
			return;
		}
		try {
			customerMapper.insert(new Customer(loginId, passwordEncoder.encode(password)));
			log.info("Initial customer created");
		}
		catch (DuplicateKeyException e) {
			log.info("Initial customer already created by another instance");
		}
	}

}
