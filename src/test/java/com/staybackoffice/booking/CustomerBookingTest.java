package com.staybackoffice.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.staybackoffice.auth.AccessTokenIssuer;
import com.staybackoffice.auth.Customer;
import com.staybackoffice.auth.CustomerMapper;
import com.staybackoffice.property.Property;
import com.staybackoffice.property.PropertyMapper;
import com.staybackoffice.property.RoomStockMapper;
import com.staybackoffice.property.RoomType;
import com.staybackoffice.property.RoomTypeMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerBookingTest {

	private static final String PREFIX = "customer-test-";
	private static final String PASSWORD = "customer-test-password";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CustomerMapper customerMapper;

	@Autowired
	private PropertyMapper propertyMapper;

	@Autowired
	private RoomTypeMapper roomTypeMapper;

	@Autowired
	private RoomStockMapper roomStockMapper;

	@Autowired
	private BookingMapper bookingMapper;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private AccessTokenIssuer accessTokenIssuer;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private Clock clock;

	@Value("${auth.api-key}")
	private String apiKey;

	private LocalDate today;
	private long propertyId;
	private long roomTypeId;
	private Customer customer;
	private String token;
	private String otherToken;

	@BeforeEach
	void setUp() {
		today = LocalDate.now(clock);
		Property property = new Property(PREFIX + "property", LocalDateTime.now(clock));
		propertyMapper.insert(property);
		propertyId = property.getId();
		roomTypeId = insertRoomType("스탠다드");
		customer = new Customer(PREFIX + "me", passwordEncoder.encode(PASSWORD));
		customerMapper.insert(customer);
		Customer other = new Customer(PREFIX + "other", "unused");
		customerMapper.insert(other);
		token = accessTokenIssuer.issueForCustomer(customer.getId()).accessToken();
		otherToken = accessTokenIssuer.issueForCustomer(other.getId()).accessToken();
	}

	@AfterEach
	void tearDown() {
		String properties = "(SELECT id FROM property WHERE name LIKE '" + PREFIX + "%')";
		String roomTypes = "(SELECT id FROM room_type WHERE property_id IN " + properties + ")";
		jdbcTemplate.update("DELETE FROM booking WHERE room_type_id IN " + roomTypes);
		jdbcTemplate.update("DELETE FROM room_stock WHERE room_type_id IN " + roomTypes);
		jdbcTemplate.update("DELETE FROM room_type WHERE property_id IN " + properties);
		jdbcTemplate.update("DELETE FROM property WHERE name LIKE ?", PREFIX + "%");
		jdbcTemplate.update("DELETE FROM customer WHERE login_id LIKE ?", PREFIX + "%");
	}

	@Test
	void logsInAndRejectsWrongPassword() throws Exception {
		String response = login(PREFIX + "me", PASSWORD).andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		send(get("/api/bookings"), JsonPath.read(response, "$.accessToken")).andExpect(status().isOk());

		login(PREFIX + "me", "wrong").andExpect(status().isUnauthorized());
		login(PREFIX + "unknown", PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void doesNotAcceptAdminTokenOrDeletedCustomer() throws Exception {
		send(get("/api/bookings"), accessTokenIssuer.issueForAdmin(customer.getId()).accessToken())
			.andExpect(status().isUnauthorized());

		jdbcTemplate.update("DELETE FROM customer WHERE id = ?", customer.getId());

		send(get("/api/bookings"), token).andExpect(status().isUnauthorized());
	}

	@Test
	void listsOnlyOwnBookings() throws Exception {
		setStocks(roomTypeId, 0, 1, 5);
		String first = book(token);
		String second = book(token);
		book(otherToken);
		mockMvc.perform(post("/api/bookings").header("X-API-Key", apiKey)
			.contentType(MediaType.APPLICATION_JSON)
			.content(body())).andExpect(status().isCreated());

		send(get("/api/bookings"), token).andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].bookingNumber").value(second))
			.andExpect(jsonPath("$[1].bookingNumber").value(first))
			.andExpect(jsonPath("$[0].propertyName").value(PREFIX + "property"))
			.andExpect(jsonPath("$[0].roomTypeName").value("스탠다드"))
			.andExpect(jsonPath("$[0].guestName").value("홍길동"))
			.andExpect(jsonPath("$[0].checkIn").value(today.toString()))
			.andExpect(jsonPath("$[0].checkOut").value(today.plusDays(2).toString()))
			.andExpect(jsonPath("$[0].status").value("PENDING"))
			.andExpect(jsonPath("$[0].amount").value(200_000))
			.andExpect(jsonPath("$[0].expiresAt").isNotEmpty());
		mockMvc.perform(get("/api/bookings").header("X-API-Key", apiKey)).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsPaymentAndCancelOfOthersBooking() throws Exception {
		setStocks(roomTypeId, 0, 1, 5);
		Booking booking = bookingMapper.findByBookingNumber(book(otherToken)).orElseThrow();

		send(post("/api/bookings/" + booking.getBookingNumber() + "/payments"), token)
			.andExpect(status().isForbidden());
		bookingMapper.updateStatus(booking.getId(), BookingStatus.CONFIRMED);
		send(post("/api/bookings/" + booking.getBookingNumber() + "/cancel"), token)
			.andExpect(status().isForbidden());

		assertThat(bookingMapper.findByBookingNumber(booking.getBookingNumber()).orElseThrow().getStatus())
			.isEqualTo(BookingStatus.CONFIRMED);
		send(post("/api/bookings/" + booking.getBookingNumber() + "/cancel"), otherToken)
			.andExpect(status().isNoContent());
	}

	@Test
	void showsOnlyRoomTypesAvailableForWholeStay() throws Exception {
		setStocks(roomTypeId, 0, 0, 5);
		setStocks(roomTypeId, 1, 1, 3);
		setStocks(roomTypeId, 2, 2, 1);
		long soldOutOnSecondNight = insertRoomType("매진");
		setStocks(soldOutOnSecondNight, 0, 0, 5);
		setStocks(soldOutOnSecondNight, 1, 1, 0);
		long withoutSecondNight = insertRoomType("미설정");
		setStocks(withoutSecondNight, 0, 0, 5);

		String response = findAvailable(0, 2).andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		String mine = "$[?(@.propertyName == '" + PREFIX + "property')]";
		assertThat(JsonPath.<List<Integer>>read(response, mine + ".roomTypeId")).containsExactly((int) roomTypeId);
		assertThat(JsonPath.<List<Integer>>read(response, mine + ".remainingQuantity")).containsExactly(3);
		assertThat(JsonPath.<List<Integer>>read(response, mine + ".price")).containsExactly(100_000);
	}

	@Test
	void rejectsInvalidAvailabilityRequest() throws Exception {
		findAvailable(0, 0).andExpect(status().isBadRequest());
		findAvailable(-1, 1).andExpect(status().isBadRequest());
		findAvailable(0, 31).andExpect(status().isBadRequest());
		send(get("/api/room-types"), token).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/room-types")).andExpect(status().isUnauthorized());
	}

	private ResultActions login(String loginId, String password) throws Exception {
		return mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
			.content("{\"loginId\":\"%s\",\"password\":\"%s\"}".formatted(loginId, password)));
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String accessToken) throws Exception {
		return mockMvc.perform(request.header("Authorization", "Bearer " + accessToken));
	}

	private ResultActions findAvailable(int checkInOffset, int checkOutOffset) throws Exception {
		return send(get("/api/room-types").param("checkIn", today.plusDays(checkInOffset).toString())
			.param("checkOut", today.plusDays(checkOutOffset).toString()), token);
	}

	private String book(String accessToken) throws Exception {
		String response = send(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body()),
				accessToken)
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(response, "$.bookingNumber");
	}

	private String body() {
		return "{\"roomTypeId\":%d,\"guestName\":\"홍길동\",\"checkIn\":\"%s\",\"checkOut\":\"%s\"}"
			.formatted(roomTypeId, today, today.plusDays(2));
	}

	private long insertRoomType(String name) {
		RoomType roomType = new RoomType(propertyId, name, 100_000, LocalDateTime.now(clock));
		roomTypeMapper.insert(roomType);
		return roomType.getId();
	}

	private void setStocks(long targetId, int startOffset, int endOffset, int quantity) {
		roomStockMapper.upsertTotalQuantity(targetId,
				today.plusDays(startOffset).datesUntil(today.plusDays(endOffset + 1)).toList(), quantity);
	}

}
