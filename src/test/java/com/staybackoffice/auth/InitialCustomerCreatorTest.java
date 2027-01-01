package com.staybackoffice.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class InitialCustomerCreatorTest {

	private static final ApplicationArguments NO_ARGUMENTS = new DefaultApplicationArguments();

	private final CustomerMapper customerMapper = mock(CustomerMapper.class);
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@Test
	void createsCustomerWithHashedPassword() {
		creator("customer", "password").run(NO_ARGUMENTS);

		ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
		verify(customerMapper).insert(captor.capture());
		assertThat(captor.getValue().getLoginId()).isEqualTo("customer");
		assertThat(passwordEncoder.matches("password", captor.getValue().getPasswordHash())).isTrue();
	}

	@Test
	void startsWithoutCustomerWhenNotConfigured() {
		creator("", "").run(NO_ARGUMENTS);
		creator("customer", null).run(NO_ARGUMENTS);

		verify(customerMapper, never()).insert(any());
	}

	@Test
	void doesNothingWhenCustomerExists() {
		given(customerMapper.findByLoginId("customer")).willReturn(Optional.of(new Customer("customer", "hash")));

		creator("customer", "password").run(NO_ARGUMENTS);

		verify(customerMapper, never()).insert(any());
	}

	@Test
	void ignoresDuplicateWhenAnotherInstanceCreatedCustomer() {
		willThrow(new DuplicateKeyException("duplicate")).given(customerMapper).insert(any());

		assertThatCode(() -> creator("customer", "password").run(NO_ARGUMENTS)).doesNotThrowAnyException();
	}

	private InitialCustomerCreator creator(String loginId, String password) {
		return new InitialCustomerCreator(customerMapper, passwordEncoder,
				new AuthProperties("x".repeat(32), "api-key", null, null, loginId, password));
	}

}
