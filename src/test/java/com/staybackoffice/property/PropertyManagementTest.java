package com.staybackoffice.property;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import com.staybackoffice.auth.AccessTokenIssuer;
import com.staybackoffice.auth.AdminRole;
import com.staybackoffice.auth.AdminUser;
import com.staybackoffice.auth.AdminUserMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PropertyManagementTest {

	private static final String PREFIX = "property-test-";
	private static final long UNKNOWN_ID = 999_999_999L;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PropertyMapper propertyMapper;

	@Autowired
	private RoomTypeMapper roomTypeMapper;

	@Autowired
	private AdminUserMapper adminUserMapper;

	@Autowired
	private AccessTokenIssuer accessTokenIssuer;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private Clock clock;

	private LocalDate today;
	private long ownPropertyId;
	private long otherPropertyId;
	private long ownRoomTypeId;
	private long otherRoomTypeId;
	private String operatorToken;
	private String managerToken;

	@BeforeEach
	void setUp() {
		today = LocalDate.now(clock);
		ownPropertyId = insertProperty("own");
		otherPropertyId = insertProperty("other");
		ownRoomTypeId = insertRoomType(ownPropertyId);
		otherRoomTypeId = insertRoomType(otherPropertyId);
		operatorToken = insertAdmin("operator", AdminRole.OPERATOR, null);
		managerToken = insertAdmin("manager", AdminRole.PROPERTY_MANAGER, ownPropertyId);
	}

	@AfterEach
	void tearDown() {
		String properties = "(SELECT id FROM property WHERE name LIKE '" + PREFIX + "%')";
		jdbcTemplate.update("DELETE FROM admin_user WHERE login_id LIKE ?", PREFIX + "%");
		jdbcTemplate.update("DELETE FROM room_stock WHERE room_type_id IN (SELECT id FROM room_type WHERE property_id IN "
				+ properties + ")");
		jdbcTemplate.update("DELETE FROM room_type WHERE property_id IN " + properties);
		jdbcTemplate.update("DELETE FROM property WHERE name LIKE ?", PREFIX + "%");
	}

	@Test
	void operatorSetsUpPropertyAndManagerSetsUpRooms() throws Exception {
		long propertyId = createdId(send(post("/admin/properties"), operatorToken, propertyBody("new")));
		createdId(send(post("/admin/property-managers"), operatorToken,
				managerBody("new-manager", "test-password", propertyId)));
		String token = JsonPath.read(mockMvc
			.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"loginId\":\"%snew-manager\",\"password\":\"test-password\"}".formatted(PREFIX)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.accessToken");

		long roomTypeId = createdId(send(post("/admin/properties/" + propertyId + "/room-types"), token,
				roomTypeBody("디럭스", 120_000)));
		setStocks(token, roomTypeId, today, today.plusDays(2), 10).andExpect(status().isNoContent());

		assertThat(roomTypeMapper.findById(roomTypeId).orElseThrow().getPropertyId()).isEqualTo(propertyId);
		assertThat(stocks(roomTypeId)).containsExactly("10/10", "10/10", "10/10");
		assertThat(jdbcTemplate.queryForList("SELECT stay_date FROM room_stock WHERE room_type_id = ? ORDER BY stay_date",
				LocalDate.class, roomTypeId)).containsExactly(today, today.plusDays(1), today.plusDays(2));
	}

	@Test
	void managerUpdatesOwnPropertyAndRoomType() throws Exception {
		send(put("/admin/properties/" + ownPropertyId), managerToken, propertyBody("renamed"))
			.andExpect(status().isNoContent());
		send(put("/admin/properties/" + ownPropertyId), managerToken, propertyBody("renamed"))
			.andExpect(status().isNoContent());
		send(put("/admin/room-types/" + ownRoomTypeId), managerToken, roomTypeBody("스위트", 200_000))
			.andExpect(status().isNoContent());

		assertThat(propertyMapper.findById(ownPropertyId).orElseThrow().getName()).isEqualTo(PREFIX + "renamed");
		RoomType roomType = roomTypeMapper.findById(ownRoomTypeId).orElseThrow();
		assertThat(roomType.getName()).isEqualTo("스위트");
		assertThat(roomType.getPrice()).isEqualTo(200_000);
	}

	@Test
	void managerCannotChangeOtherProperty() throws Exception {
		send(put("/admin/properties/" + otherPropertyId), managerToken, propertyBody("hijacked"))
			.andExpect(status().isForbidden());
		send(post("/admin/properties/" + otherPropertyId + "/room-types"), managerToken, roomTypeBody("침입", 1))
			.andExpect(status().isForbidden());
		send(put("/admin/room-types/" + otherRoomTypeId), managerToken, roomTypeBody("침입", 1))
			.andExpect(status().isForbidden());
		setStocks(managerToken, otherRoomTypeId, today, today, 5).andExpect(status().isForbidden());

		assertThat(propertyMapper.findById(otherPropertyId).orElseThrow().getName()).isEqualTo(PREFIX + "other");
		assertThat(roomTypeMapper.findById(otherRoomTypeId).orElseThrow().getPrice()).isEqualTo(100_000);
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM room_type WHERE property_id = ?", Integer.class,
				otherPropertyId)).isEqualTo(1);
		assertThat(stocks(otherRoomTypeId)).isEmpty();
	}

	@Test
	void managerWithoutPropertyCannotChangeAnyProperty() throws Exception {
		String token = insertAdmin("unassigned", AdminRole.PROPERTY_MANAGER, null);

		send(put("/admin/properties/" + ownPropertyId), token, propertyBody("hijacked"))
			.andExpect(status().isForbidden());
	}

	@Test
	void restrictsOperationsByRole() throws Exception {
		send(post("/admin/properties"), managerToken, propertyBody("new")).andExpect(status().isForbidden());
		send(post("/admin/property-managers"), managerToken,
				managerBody("new-manager", "test-password", ownPropertyId))
			.andExpect(status().isForbidden());
		setStocks(operatorToken, ownRoomTypeId, today, today, 5).andExpect(status().isForbidden());
		mockMvc.perform(post("/admin/properties").contentType(MediaType.APPLICATION_JSON).content(propertyBody("new")))
			.andExpect(status().isUnauthorized());
		send(put("/admin/room-types/" + otherRoomTypeId), operatorToken, roomTypeBody("스위트", 200_000))
			.andExpect(status().isNoContent());
	}

	@Test
	void keepsBookedQuantityWhenTotalChanges() throws Exception {
		setStocks(managerToken, ownRoomTypeId, today, today.plusDays(1), 10).andExpect(status().isNoContent());
		bookRooms(today.plusDays(1), 7);

		setStocks(managerToken, ownRoomTypeId, today, today.plusDays(2), 12).andExpect(status().isNoContent());
		assertThat(stocks(ownRoomTypeId)).containsExactly("12/12", "12/5", "12/12");

		setStocks(managerToken, ownRoomTypeId, today.plusDays(1), today.plusDays(1), 7)
			.andExpect(status().isNoContent());
		assertThat(stocks(ownRoomTypeId)).containsExactly("12/12", "7/0", "12/12");
	}

	@Test
	void rejectsWholePeriodWhenAnyDateIsBelowBookedQuantity() throws Exception {
		setStocks(managerToken, ownRoomTypeId, today, today.plusDays(1), 10).andExpect(status().isNoContent());
		bookRooms(today.plusDays(1), 7);

		setStocks(managerToken, ownRoomTypeId, today, today.plusDays(2), 6).andExpect(status().isConflict());

		assertThat(stocks(ownRoomTypeId)).containsExactly("10/10", "10/3");
	}

	@Test
	void validatesStockRequest() throws Exception {
		setStocks(managerToken, ownRoomTypeId, today, today.plusDays(365), 0).andExpect(status().isNoContent());
		setStocks(managerToken, ownRoomTypeId, today.minusDays(1), today, 1).andExpect(status().isBadRequest());
		setStocks(managerToken, ownRoomTypeId, today.plusDays(1), today, 1).andExpect(status().isBadRequest());
		setStocks(managerToken, ownRoomTypeId, today, today.plusDays(366), 1).andExpect(status().isBadRequest());
		setStocks(managerToken, ownRoomTypeId, today, today, -1).andExpect(status().isBadRequest());
		setStocks(managerToken, ownRoomTypeId, today, today, 1001).andExpect(status().isBadRequest());
		send(put("/admin/room-types/" + ownRoomTypeId + "/stocks"), managerToken, "{}")
			.andExpect(status().isBadRequest());
		setStocks(managerToken, UNKNOWN_ID, today, today, 1).andExpect(status().isNotFound());
	}

	@Test
	void validatesPropertyAndRoomTypeRequest() throws Exception {
		send(post("/admin/properties"), operatorToken, "{\"name\":\" \"}").andExpect(status().isBadRequest());
		send(post("/admin/properties"), operatorToken, propertyBody("x".repeat(100)))
			.andExpect(status().isBadRequest());
		send(post("/admin/properties/" + ownPropertyId + "/room-types"), managerToken, roomTypeBody("무료", 0))
			.andExpect(status().isBadRequest());
		send(post("/admin/properties/" + ownPropertyId + "/room-types"), managerToken, "{\"name\":\"가격 없음\"}")
			.andExpect(status().isBadRequest());
		send(put("/admin/properties/" + UNKNOWN_ID), operatorToken, propertyBody("new"))
			.andExpect(status().isNotFound());
		send(post("/admin/properties/" + UNKNOWN_ID + "/room-types"), operatorToken, roomTypeBody("스위트", 1))
			.andExpect(status().isNotFound());
		send(put("/admin/room-types/" + UNKNOWN_ID), operatorToken, roomTypeBody("스위트", 1))
			.andExpect(status().isNotFound());
	}

	@Test
	void validatesPropertyManagerRequestWithoutLoggingPassword(CapturedOutput output) throws Exception {
		createManager("manager", "test-password", ownPropertyId).andExpect(status().isConflict());
		createManager("new-manager", "test-password", UNKNOWN_ID).andExpect(status().isNotFound());
		createManager("new-manager", "leak-7c", ownPropertyId).andExpect(status().isBadRequest());
		createManager("new-manager", "leak-73" + "x".repeat(66), ownPropertyId).andExpect(status().isBadRequest());
		createManager("new-manager", "leak-비밀번호", ownPropertyId).andExpect(status().isBadRequest());
		createManager("x".repeat(50), "leak-login-id", ownPropertyId).andExpect(status().isBadRequest());

		assertThat(output).doesNotContain("leak-");
		assertThat(adminUserMapper.findByLoginId(PREFIX + "new-manager")).isEmpty();
	}

	private ResultActions createManager(String loginId, String password, long propertyId) throws Exception {
		return send(post("/admin/property-managers"), operatorToken, managerBody(loginId, password, propertyId));
	}

	private ResultActions setStocks(String token, long roomTypeId, LocalDate startDate, LocalDate endDate,
			int totalQuantity) throws Exception {
		return send(put("/admin/room-types/" + roomTypeId + "/stocks"), token,
				"{\"startDate\":\"%s\",\"endDate\":\"%s\",\"totalQuantity\":%d}".formatted(startDate, endDate,
						totalQuantity));
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
		return mockMvc.perform(request.header("Authorization", "Bearer " + token)
			.contentType(MediaType.APPLICATION_JSON)
			.content(body));
	}

	private long createdId(ResultActions result) throws Exception {
		String body = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	private String propertyBody(String name) {
		return "{\"name\":\"%s%s\"}".formatted(PREFIX, name);
	}

	private String roomTypeBody(String name, long price) {
		return "{\"name\":\"%s\",\"price\":%d}".formatted(name, price);
	}

	private String managerBody(String loginId, String password, long propertyId) {
		return "{\"loginId\":\"%s%s\",\"password\":\"%s\",\"propertyId\":%d}".formatted(PREFIX, loginId, password,
				propertyId);
	}

	private long insertProperty(String name) {
		Property property = new Property(PREFIX + name, LocalDateTime.now(clock));
		propertyMapper.insert(property);
		return property.getId();
	}

	private long insertRoomType(long propertyId) {
		RoomType roomType = new RoomType(propertyId, "스탠다드", 100_000, LocalDateTime.now(clock));
		roomTypeMapper.insert(roomType);
		return roomType.getId();
	}

	private String insertAdmin(String loginId, AdminRole role, Long propertyId) {
		AdminUser admin = new AdminUser(PREFIX + loginId, "unused", role, propertyId);
		adminUserMapper.insert(admin);
		return accessTokenIssuer.issueForAdmin(admin.getId()).accessToken();
	}

	private void bookRooms(LocalDate stayDate, int quantity) {
		jdbcTemplate.update(
				"UPDATE room_stock SET remaining_quantity = remaining_quantity - ? WHERE room_type_id = ? AND stay_date = ?",
				quantity, ownRoomTypeId, stayDate);
	}

	private List<String> stocks(long roomTypeId) {
		List<Map<String, Object>> rows = jdbcTemplate.queryForList(
				"SELECT total_quantity, remaining_quantity FROM room_stock WHERE room_type_id = ? ORDER BY stay_date",
				roomTypeId);
		return rows.stream().map(row -> row.get("total_quantity") + "/" + row.get("remaining_quantity")).toList();
	}

}
