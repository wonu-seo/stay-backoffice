package com.staybackoffice.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class InitialOperatorCreatorTest {

	private static final ApplicationArguments NO_ARGUMENTS = new DefaultApplicationArguments();

	private final AdminUserMapper adminUserMapper = mock(AdminUserMapper.class);
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@Test
	void createsOperatorWithHashedPasswordWhenNoneExists() {
		creator("operator", "password").run(NO_ARGUMENTS);

		ArgumentCaptor<AdminUser> captor = ArgumentCaptor.forClass(AdminUser.class);
		verify(adminUserMapper).insert(captor.capture());
		AdminUser created = captor.getValue();
		assertThat(created.getLoginId()).isEqualTo("operator");
		assertThat(created.getRole()).isEqualTo(AdminRole.OPERATOR);
		assertThat(created.getPropertyId()).isNull();
		assertThat(passwordEncoder.matches("password", created.getPasswordHash())).isTrue();
	}

	@Test
	void doesNothingWhenOperatorExists() {
		given(adminUserMapper.existsByRole(AdminRole.OPERATOR)).willReturn(true);

		creator("", "").run(NO_ARGUMENTS);

		verify(adminUserMapper, never()).insert(any());
	}

	@Test
	void failsWhenNoOperatorExistsAndPasswordIsBlank() {
		InitialOperatorCreator creator = creator("operator", "");

		assertThatThrownBy(() -> creator.run(NO_ARGUMENTS)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void ignoresDuplicateWhenAnotherInstanceCreatedOperator() {
		given(adminUserMapper.existsByRole(AdminRole.OPERATOR)).willReturn(false, true);
		willThrow(new DuplicateKeyException("duplicate")).given(adminUserMapper).insert(any());

		InitialOperatorCreator creator = creator("operator", "password");

		assertThatCode(() -> creator.run(NO_ARGUMENTS)).doesNotThrowAnyException();
	}

	@Test
	void failsWhenLoginIdBelongsToNonOperator() {
		willThrow(new DuplicateKeyException("duplicate")).given(adminUserMapper).insert(any());

		InitialOperatorCreator creator = creator("manager", "password");

		assertThatThrownBy(() -> creator.run(NO_ARGUMENTS)).isInstanceOf(DuplicateKeyException.class);
	}

	private InitialOperatorCreator creator(String loginId, String password) {
		return new InitialOperatorCreator(adminUserMapper, passwordEncoder,
				new AuthProperties("x".repeat(32), "api-key", loginId, password, null, null));
	}

}
