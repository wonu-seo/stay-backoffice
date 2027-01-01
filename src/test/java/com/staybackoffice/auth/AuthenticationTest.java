package com.staybackoffice.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.staybackoffice.property.Property;
import com.staybackoffice.property.PropertyMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticationTest.ProbeController.class)
class AuthenticationTest {

	private static final String LOGIN_ID = "auth-test-manager";
	private static final String PASSWORD = "auth-test-password";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AdminUserMapper adminUserMapper;

	@Autowired
	private PropertyMapper propertyMapper;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private AccessTokenIssuer accessTokenIssuer;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	private AuthProperties authProperties;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Property property;
	private AdminUser manager;

	@BeforeEach
	void setUp() {
		property = new Property("인증 테스트 숙소", LocalDateTime.now());
		propertyMapper.insert(property);
		manager = new AdminUser(LOGIN_ID, passwordEncoder.encode(PASSWORD), AdminRole.PROPERTY_MANAGER,
				property.getId());
		adminUserMapper.insert(manager);
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("DELETE FROM admin_user WHERE login_id = ?", LOGIN_ID);
		jdbcTemplate.update("DELETE FROM property WHERE id = ?", property.getId());
	}

	@Test
	void issuesThirtyMinuteTokenWithoutRoleOnLogin() throws Exception {
		login(LOGIN_ID, PASSWORD).andExpect(status().isOk())
			.andExpect(jsonPath("$.accessToken").isNotEmpty())
			.andExpect(jsonPath("$.expiresIn").value(1800));

		Jwt jwt = jwtDecoder.decode(validToken());
		assertThat(jwt.getSubject()).isEqualTo(String.valueOf(manager.getId()));
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
		assertThat(jwt.getClaims()).containsOnlyKeys("sub", "aud", "iat", "exp");
	}

	@Test
	void rejectsWrongPasswordAndUnknownLoginId() throws Exception {
		login(LOGIN_ID, "wrong").andExpect(status().isUnauthorized());
		login("auth-test-unknown", PASSWORD).andExpect(status().isUnauthorized());
		login(LOGIN_ID, "x".repeat(100)).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void allowsLoginWithExpiredTokenInHeader() throws Exception {
		mockMvc
			.perform(post("/admin/login").header("Authorization", "Bearer " + expiredToken())
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody(LOGIN_ID, PASSWORD)))
			.andExpect(status().isOk());
	}

	@Test
	void rejectsAdminRequestWithoutValidToken() throws Exception {
		mockMvc.perform(get("/admin/probe")).andExpect(status().isUnauthorized());
		requestAdmin("not-a-token").andExpect(status().isUnauthorized());
		requestAdmin(expiredToken()).andExpect(status().isUnauthorized());
		requestAdmin(forgedToken()).andExpect(status().isUnauthorized());
		requestAdmin(tokenWithoutSubject()).andExpect(status().isUnauthorized());
	}

	@Test
	void providesRoleAndPropertyFromDatabase() throws Exception {
		requestAdmin(validToken()).andExpect(status().isOk())
			.andExpect(jsonPath("$.loginId").value(LOGIN_ID))
			.andExpect(jsonPath("$.role").value("PROPERTY_MANAGER"))
			.andExpect(jsonPath("$.propertyId").value(property.getId()));
	}

	@Test
	void appliesRoleChangeToAlreadyIssuedToken() throws Exception {
		String token = validToken();
		requestAdmin(token).andExpect(jsonPath("$.role").value("PROPERTY_MANAGER"));

		jdbcTemplate.update("UPDATE admin_user SET role = 'OPERATOR', property_id = NULL WHERE id = ?",
				manager.getId());

		requestAdmin(token).andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("OPERATOR"))
			.andExpect(jsonPath("$.propertyId").isEmpty());
	}

	@Test
	void rejectsIssuedTokenAfterAccountIsDeleted() throws Exception {
		String token = validToken();
		requestAdmin(token).andExpect(status().isOk());

		jdbcTemplate.update("DELETE FROM admin_user WHERE id = ?", manager.getId());

		requestAdmin(token).andExpect(status().isUnauthorized());
	}

	@Test
	void requiresApiKeyForBookingApi() throws Exception {
		mockMvc.perform(get("/api/probe")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/probe").header("X-API-Key", "wrong")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/probe").header("Authorization", "Bearer " + validToken()))
			.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/probe").header("X-API-Key", authProperties.apiKey()))
			.andExpect(status().isOk())
			.andExpect(content().string("ok"));
	}

	@Test
	void doesNotAcceptCustomerTokenWithSameIdForAdmin() throws Exception {
		requestAdmin(accessTokenIssuer.issueForCustomer(manager.getId()).accessToken())
			.andExpect(status().isUnauthorized());
	}

	@Test
	void doesNotAcceptApiKeyForAdmin() throws Exception {
		mockMvc.perform(get("/admin/probe").header("X-API-Key", authProperties.apiKey()))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void allowsHealthAndDeniesUnlistedPath() throws Exception {
		mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mockMvc.perform(get("/probe")).andExpect(status().isForbidden());
	}

	@Test
	void allowsOnlyReadingScreens() throws Exception {
		mockMvc.perform(get("/screen/booking.html")).andExpect(status().isOk());
		mockMvc.perform(get("/screen/admin.html")).andExpect(status().isOk());
		mockMvc.perform(post("/screen/admin.html")).andExpect(status().isForbidden());
	}

	private ResultActions login(String loginId, String password) throws Exception {
		return mockMvc.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON)
			.content(loginBody(loginId, password)));
	}

	private String loginBody(String loginId, String password) {
		return "{\"loginId\":\"%s\",\"password\":\"%s\"}".formatted(loginId, password);
	}

	private ResultActions requestAdmin(String token) throws Exception {
		return mockMvc.perform(get("/admin/probe").header("Authorization", "Bearer " + token));
	}

	private String validToken() {
		return accessTokenIssuer.issueForAdmin(manager.getId()).accessToken();
	}

	private String expiredToken() {
		Instant now = Instant.now();
		return encode(jwtEncoder, now.minusSeconds(1800), now.minusSeconds(1));
	}

	private String forgedToken() {
		byte[] otherSecret = "forged-secret-forged-secret-forged".getBytes(StandardCharsets.UTF_8);
		JwtEncoder otherEncoder = new NimbusJwtEncoder(
				new ImmutableSecret<>(new SecretKeySpec(otherSecret, "HmacSHA256")));
		Instant now = Instant.now();
		return encode(otherEncoder, now, now.plusSeconds(1800));
	}

	private String tokenWithoutSubject() {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.audience(List.of("ADMIN"))
			.issuedAt(now)
			.expiresAt(now.plusSeconds(1800))
			.build();
		return jwtEncoder
			.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
	}

	private String encode(JwtEncoder encoder, Instant issuedAt, Instant expiresAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(String.valueOf(manager.getId()))
			.audience(List.of("ADMIN"))
			.issuedAt(issuedAt)
			.expiresAt(expiresAt)
			.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
	}

	@RestController
	static class ProbeController {

		@GetMapping("/admin/probe")
		AdminPrincipal admin(@AuthenticationPrincipal AdminPrincipal principal) {
			return principal;
		}

		@GetMapping({ "/api/probe", "/probe" })
		String open() {
			return "ok";
		}

	}

}
