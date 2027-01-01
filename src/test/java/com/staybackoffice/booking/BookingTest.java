package com.staybackoffice.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class BookingTest {

	private static final String PREFIX = "booking-test-";
	private static final long UNKNOWN_ID = 999_999_999L;
	private static final LocalDateTime LONG_AGO = LocalDateTime.of(2000, 1, 1, 0, 10);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PropertyMapper propertyMapper;

	@Autowired
	private RoomTypeMapper roomTypeMapper;

	@Autowired
	private RoomStockMapper roomStockMapper;

	@Autowired
	private BookingMapper bookingMapper;

	@Autowired
	private BookingExpiryService bookingExpiryService;

	@MockitoSpyBean
	private BookingNumberGenerator bookingNumberGenerator;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private Clock clock;

	@Value("${auth.api-key}")
	private String apiKey;

	private LocalDate today;
	private long propertyId;
	private long roomTypeId;

	@BeforeEach
	void setUp() {
		today = LocalDate.now(clock);
		Property property = new Property(PREFIX + "property", LocalDateTime.now(clock));
		propertyMapper.insert(property);
		propertyId = property.getId();
		RoomType roomType = new RoomType(propertyId, "스탠다드", 100_000, LocalDateTime.now(clock));
		roomTypeMapper.insert(roomType);
		roomTypeId = roomType.getId();
	}

	@AfterEach
	void tearDown() {
		String properties = "(SELECT id FROM property WHERE name LIKE '" + PREFIX + "%')";
		String roomTypes = "(SELECT id FROM room_type WHERE property_id IN " + properties + ")";
		jdbcTemplate.update("DELETE FROM booking WHERE room_type_id IN " + roomTypes);
		jdbcTemplate.update("DELETE FROM room_stock WHERE room_type_id IN " + roomTypes);
		jdbcTemplate.update("DELETE FROM room_type WHERE property_id IN " + properties);
		jdbcTemplate.update("DELETE FROM property WHERE name LIKE ?", PREFIX + "%");
	}

	@Test
	void createsPendingBookingAndDeductsStockExceptCheckOutDate() throws Exception {
		setStocks(0, 3, 5);
		LocalDateTime before = LocalDateTime.now(clock).minusSeconds(1);

		Booking booking = createBooking(0, 3);

		assertThat(remaining()).containsExactly(4, 4, 4, 5);
		assertThat(booking.getBookingNumber()).matches("\\d{8}-[2-9A-HJ-NP-Z]{6}");
		assertThat(booking.getPropertyId()).isEqualTo(propertyId);
		assertThat(booking.getRoomTypeId()).isEqualTo(roomTypeId);
		assertThat(booking.getGuestName()).isEqualTo("홍길동");
		assertThat(booking.getCheckIn()).isEqualTo(today);
		assertThat(booking.getCheckOut()).isEqualTo(today.plusDays(3));
		assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
		assertThat(booking.getAmount()).isEqualTo(300_000);
		assertThat(booking.getCreatedAt()).isBetween(before, LocalDateTime.now(clock).plusSeconds(1));
		assertThat(booking.getExpiresAt()).isEqualTo(booking.getCreatedAt().plusMinutes(10));
	}

	@Test
	void rejectsWholeStayWhenAnyDateIsSoldOut() throws Exception {
		setStocks(0, 2, 5);
		setStocks(1, 1, 0);

		requestBooking(roomTypeId, 0, 3).andExpect(status().isConflict());

		assertThat(remaining()).containsExactly(5, 0, 5);
		assertThat(bookingCount()).isZero();
	}

	@Test
	void rejectsWholeStayWhenAnyDateHasNoStockRow() throws Exception {
		setStocks(0, 1, 5);

		requestBooking(roomTypeId, 0, 3).andExpect(status().isConflict());

		assertThat(remaining()).containsExactly(5, 5);
		assertThat(bookingCount()).isZero();
	}

	@Test
	void sellsLastRoomOnlyOnce() throws Exception {
		setStocks(0, 0, 1);

		requestBooking(roomTypeId, 0, 1).andExpect(status().isCreated());
		requestBooking(roomTypeId, 0, 1).andExpect(status().isConflict());

		assertThat(remaining()).containsExactly(0);
		assertThat(bookingCount()).isEqualTo(1);
	}

	@Test
	void validatesBookingRequest() throws Exception {
		setStocks(0, 30, 5);

		requestBooking(roomTypeId, 0, 30).andExpect(status().isCreated());
		requestBooking(roomTypeId, 0, 31).andExpect(status().isBadRequest());
		requestBooking(roomTypeId, 0, 0).andExpect(status().isBadRequest());
		requestBooking(roomTypeId, 1, 0).andExpect(status().isBadRequest());
		requestBooking(roomTypeId, -1, 1).andExpect(status().isBadRequest());
		requestBooking(roomTypeId, 365, 366).andExpect(status().isConflict());
		requestBooking(roomTypeId, 366, 367).andExpect(status().isBadRequest());
		requestBooking(UNKNOWN_ID, 0, 1).andExpect(status().isNotFound());
		send("{}").andExpect(status().isBadRequest());
		send(body(roomTypeId, " ", 0, 1)).andExpect(status().isBadRequest());
		send(body(roomTypeId, "x".repeat(101), 0, 1)).andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
			.content(body(roomTypeId, "홍길동", 0, 1))).andExpect(status().isUnauthorized());
	}

	@Test
	void retriesWithNewNumberWhenNumberIsTaken() throws Exception {
		setStocks(0, 0, 5);
		String taken = createBooking(0, 1).getBookingNumber();
		doReturn(taken).doCallRealMethod().when(bookingNumberGenerator).generate(any());

		assertThat(createBooking(0, 1).getBookingNumber()).isNotEqualTo(taken);

		assertThat(remaining()).containsExactly(3);
	}

	@Test
	void rollsBackStockWhenBookingCannotBeSaved() throws Exception {
		setStocks(0, 1, 5);
		String taken = createBooking(0, 2).getBookingNumber();
		doReturn(taken).when(bookingNumberGenerator).generate(any());

		assertThatThrownBy(() -> requestBooking(roomTypeId, 0, 2))
			.hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);

		assertThat(remaining()).containsExactly(4, 4);
		assertThat(bookingCount()).isEqualTo(1);
	}

	@Test
	void expiresOverduePendingBookingsAndRestoresStock() throws Exception {
		setStocks(0, 3, 5);
		Booking overdue = createBooking(0, 2);
		Booking overdueAtBoundary = createBooking(1, 3);
		Booking notYet = createBooking(0, 1);
		setExpiresAt(overdue, LONG_AGO.minusMinutes(1));
		setExpiresAt(overdueAtBoundary, LONG_AGO);
		setExpiresAt(notYet, LONG_AGO.plusNanos(1000));
		assertThat(remaining()).containsExactly(3, 3, 4, 5);

		assertThat(bookingExpiryService.expire(LONG_AGO)).isEqualTo(2);

		assertThat(remaining()).containsExactly(4, 5, 5, 5);
		assertThat(bookingStatus(overdue)).isEqualTo(BookingStatus.EXPIRED);
		assertThat(bookingStatus(overdueAtBoundary)).isEqualTo(BookingStatus.EXPIRED);
		assertThat(bookingStatus(notYet)).isEqualTo(BookingStatus.PENDING);
	}

	@Test
	void doesNotExpireSameBookingTwice() throws Exception {
		setStocks(0, 0, 5);
		setExpiresAt(createBooking(0, 1), LONG_AGO);

		assertThat(bookingExpiryService.expire(LONG_AGO)).isEqualTo(1);
		assertThat(bookingExpiryService.expire(LONG_AGO)).isZero();

		assertThat(remaining()).containsExactly(5);
	}

	@Test
	void doesNotExpireConfirmedBooking() throws Exception {
		setStocks(0, 0, 5);
		Booking booking = createBooking(0, 1);
		setExpiresAt(booking, LONG_AGO);
		bookingMapper.updateStatus(booking.getId(), BookingStatus.CONFIRMED);

		assertThat(bookingExpiryService.expire(LONG_AGO)).isZero();

		assertThat(remaining()).containsExactly(4);
		assertThat(bookingStatus(booking)).isEqualTo(BookingStatus.CONFIRMED);
	}

	@Test
	void showsCurrentBookingByNumber() throws Exception {
		setStocks(0, 1, 5);
		Booking booking = createBooking(0, 2);

		requestDetail(booking.getBookingNumber()).andExpect(status().isOk())
			.andExpect(jsonPath("$.bookingNumber").value(booking.getBookingNumber()))
			.andExpect(jsonPath("$.roomTypeId").value(roomTypeId))
			.andExpect(jsonPath("$.guestName").value("홍길동"))
			.andExpect(jsonPath("$.checkIn").value(today.toString()))
			.andExpect(jsonPath("$.checkOut").value(today.plusDays(2).toString()))
			.andExpect(jsonPath("$.status").value("PENDING"))
			.andExpect(jsonPath("$.amount").value(200_000))
			.andExpect(jsonPath("$.expiresAt").isNotEmpty())
			.andExpect(jsonPath("$.id").doesNotExist());

		bookingMapper.updateStatus(booking.getId(), BookingStatus.CONFIRMED);

		requestDetail(booking.getBookingNumber()).andExpect(jsonPath("$.status").value("CONFIRMED"));
	}

	@Test
	void rejectsDetailOfUnknownBookingAndMissingApiKey() throws Exception {
		requestDetail("20000101-AAAAAA").andExpect(status().isNotFound());
		mockMvc.perform(get("/api/bookings/20000101-AAAAAA")).andExpect(status().isUnauthorized());
	}

	private ResultActions requestDetail(String bookingNumber) throws Exception {
		return mockMvc.perform(get("/api/bookings/" + bookingNumber).header("X-API-Key", apiKey));
	}

	private Booking createBooking(int checkInOffset, int checkOutOffset) throws Exception {
		String response = requestBooking(roomTypeId, checkInOffset, checkOutOffset).andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		String bookingNumber = JsonPath.read(response, "$.bookingNumber");
		Booking booking = bookingMapper.findByBookingNumber(bookingNumber).orElseThrow();
		assertThat(LocalDateTime.parse(JsonPath.<String>read(response, "$.expiresAt")))
			.isEqualTo(booking.getExpiresAt());
		return booking;
	}

	private ResultActions requestBooking(long roomTypeId, int checkInOffset, int checkOutOffset) throws Exception {
		return send(body(roomTypeId, "홍길동", checkInOffset, checkOutOffset));
	}

	private ResultActions send(String body) throws Exception {
		return mockMvc.perform(post("/api/bookings").header("X-API-Key", apiKey)
			.contentType(MediaType.APPLICATION_JSON)
			.content(body));
	}

	private String body(long roomTypeId, String guestName, int checkInOffset, int checkOutOffset) {
		return "{\"roomTypeId\":%d,\"guestName\":\"%s\",\"checkIn\":\"%s\",\"checkOut\":\"%s\"}".formatted(roomTypeId,
				guestName, today.plusDays(checkInOffset), today.plusDays(checkOutOffset));
	}

	private void setStocks(int startOffset, int endOffset, int quantity) {
		roomStockMapper.upsertTotalQuantity(roomTypeId,
				today.plusDays(startOffset).datesUntil(today.plusDays(endOffset + 1)).toList(), quantity);
	}

	private void setExpiresAt(Booking booking, LocalDateTime expiresAt) {
		jdbcTemplate.update("UPDATE booking SET expires_at = ? WHERE id = ?", expiresAt, booking.getId());
	}

	private BookingStatus bookingStatus(Booking booking) {
		return bookingMapper.findByBookingNumber(booking.getBookingNumber()).orElseThrow().getStatus();
	}

	private List<Integer> remaining() {
		return jdbcTemplate.queryForList(
				"SELECT remaining_quantity FROM room_stock WHERE room_type_id = ? ORDER BY stay_date", Integer.class,
				roomTypeId);
	}

	private int bookingCount() {
		return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM booking WHERE room_type_id = ?", Integer.class,
				roomTypeId);
	}

}
