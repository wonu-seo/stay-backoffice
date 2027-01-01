package com.staybackoffice.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.staybackoffice.auth.AccessTokenIssuer;
import com.staybackoffice.auth.AdminRole;
import com.staybackoffice.auth.AdminUser;
import com.staybackoffice.auth.AdminUserMapper;
import com.staybackoffice.auth.ApiCaller;
import com.staybackoffice.payment.Payment;
import com.staybackoffice.payment.PaymentGateway;
import com.staybackoffice.payment.PaymentGatewayException;
import com.staybackoffice.payment.PaymentMapper;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class BookingPaymentTest {

	private static final String PREFIX = "payment-test-";
	private static final String TRANSACTION_ID = PREFIX + "tx-1";
	private static final long AMOUNT = 200_000;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PropertyMapper propertyMapper;

	@Autowired
	private RoomTypeMapper roomTypeMapper;

	@Autowired
	private RoomStockMapper roomStockMapper;

	@Autowired
	private BookingService bookingService;

	@Autowired
	private BookingMapper bookingMapper;

	@Autowired
	private PaymentMapper paymentMapper;

	@Autowired
	private AdminUserMapper adminUserMapper;

	@Autowired
	private AccessTokenIssuer accessTokenIssuer;

	@MockitoBean
	private PaymentGateway paymentGateway;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private Clock clock;

	@Value("${auth.api-key}")
	private String apiKey;

	private long propertyId;
	private long roomTypeId;
	private Booking booking;

	@BeforeEach
	void setUp() {
		LocalDate today = LocalDate.now(clock);
		propertyId = insertProperty("own");
		RoomType roomType = new RoomType(propertyId, "스탠다드", AMOUNT / 2, LocalDateTime.now(clock));
		roomTypeMapper.insert(roomType);
		roomTypeId = roomType.getId();
		roomStockMapper.upsertTotalQuantity(roomTypeId, today.datesUntil(today.plusDays(3)).toList(), 5);
		booking = bookingService.create(ApiCaller.system(), roomTypeId, "홍길동", today, today.plusDays(2));
		when(paymentGateway.approve(any(), anyLong())).thenReturn(TRANSACTION_ID);
	}

	@AfterEach
	void tearDown() {
		String properties = "(SELECT id FROM property WHERE name LIKE '" + PREFIX + "%')";
		String roomTypes = "(SELECT id FROM room_type WHERE property_id IN " + properties + ")";
		jdbcTemplate.update("DELETE FROM admin_user WHERE login_id LIKE ?", PREFIX + "%");
		jdbcTemplate.update("DELETE FROM payment WHERE booking_id IN (SELECT id FROM booking WHERE room_type_id IN "
				+ roomTypes + ")");
		jdbcTemplate.update("DELETE FROM booking WHERE room_type_id IN " + roomTypes);
		jdbcTemplate.update("DELETE FROM room_stock WHERE room_type_id IN " + roomTypes);
		jdbcTemplate.update("DELETE FROM room_type WHERE property_id IN " + properties);
		jdbcTemplate.update("DELETE FROM property WHERE name LIKE ?", PREFIX + "%");
	}

	@Test
	void confirmsBookingWhenPaymentIsApproved() throws Exception {
		pay().andExpect(status().isNoContent());

		verify(paymentGateway).approve(booking.getBookingNumber(), AMOUNT);
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
		assertThat(payments()).containsExactly("APPROVED " + AMOUNT + " " + TRANSACTION_ID);
		assertThat(remaining()).containsExactly(4, 4, 5);
	}

	@Test
	void rejectsPaymentUnlessBookingIsPending() throws Exception {
		for (BookingStatus status : List.of(BookingStatus.CONFIRMED, BookingStatus.CANCELED, BookingStatus.EXPIRED)) {
			bookingMapper.updateStatus(booking.getId(), status);
			pay().andExpect(status().isConflict());
		}

		verify(paymentGateway, never()).approve(any(), anyLong());
	}

	@Test
	void rejectsPaymentAfterDeadlineEvenBeforeExpiryRuns() throws Exception {
		jdbcTemplate.update("UPDATE booking SET expires_at = ? WHERE id = ?", LocalDateTime.now(clock),
				booking.getId());

		pay().andExpect(status().isConflict());

		verify(paymentGateway, never()).approve(any(), anyLong());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.PENDING);
	}

	@Test
	void keepsBookingPendingWhenApprovalFails() throws Exception {
		when(paymentGateway.approve(any(), anyLong())).thenThrow(new PaymentGatewayException("failed", null))
			.thenReturn(TRANSACTION_ID);

		pay().andExpect(status().isBadGateway());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.PENDING);
		assertThat(payments()).isEmpty();

		pay().andExpect(status().isNoContent());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
	}

	@Test
	void refundsAndRestoresStockWhenCanceled() throws Exception {
		pay().andExpect(status().isNoContent());

		cancel().andExpect(status().isNoContent());

		verify(paymentGateway).refund(TRANSACTION_ID);
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CANCELED);
		assertThat(payments()).containsExactly("REFUNDED " + AMOUNT + " " + TRANSACTION_ID);
		assertThat(remaining()).containsExactly(5, 5, 5);
	}

	@Test
	void rejectsCancelUnlessBookingIsConfirmed() throws Exception {
		for (BookingStatus status : List.of(BookingStatus.PENDING, BookingStatus.CANCELED, BookingStatus.EXPIRED)) {
			bookingMapper.updateStatus(booking.getId(), status);
			cancel().andExpect(status().isConflict());
		}

		verify(paymentGateway, never()).refund(any());
		assertThat(remaining()).containsExactly(4, 4, 5);
	}

	@Test
	void changesNothingWhenAnyRefundFailsAndCanRetry() throws Exception {
		pay().andExpect(status().isNoContent());
		String secondTransactionId = PREFIX + "tx-2";
		paymentMapper.insert(new Payment(booking.getId(), AMOUNT, secondTransactionId, LocalDateTime.now(clock)));
		doThrow(new PaymentGatewayException("failed", null)).doNothing()
			.when(paymentGateway)
			.refund(secondTransactionId);

		cancel().andExpect(status().isBadGateway());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
		assertThat(payments()).allMatch(payment -> payment.startsWith("APPROVED"));
		assertThat(remaining()).containsExactly(4, 4, 5);

		cancel().andExpect(status().isNoContent());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CANCELED);
		assertThat(payments()).hasSize(2).allMatch(payment -> payment.startsWith("REFUNDED"));
		assertThat(remaining()).containsExactly(5, 5, 5);
	}

	@Test
	void adminCancelsOnlyAccessibleBooking() throws Exception {
		pay().andExpect(status().isNoContent());
		String otherManager = insertAdmin("other-manager", AdminRole.PROPERTY_MANAGER, insertProperty("other"));
		String ownManager = insertAdmin("own-manager", AdminRole.PROPERTY_MANAGER, propertyId);
		String operator = insertAdmin("operator", AdminRole.OPERATOR, null);

		cancelByAdmin(otherManager).andExpect(status().isForbidden());
		verify(paymentGateway, never()).refund(any());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);

		cancelByAdmin(ownManager).andExpect(status().isNoContent());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CANCELED);

		bookingMapper.updateStatus(booking.getId(), BookingStatus.CONFIRMED);
		cancelByAdmin(operator).andExpect(status().isNoContent());
		assertThat(bookingStatus()).isEqualTo(BookingStatus.CANCELED);
	}

	@Test
	void rejectsUnknownBookingAndMissingCredentials() throws Exception {
		String unknown = "20000101-AAAAAA";
		String number = booking.getBookingNumber();

		mockMvc.perform(post("/api/bookings/{number}/payments", unknown).header("X-API-Key", apiKey))
			.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/bookings/{number}/cancel", unknown).header("X-API-Key", apiKey))
			.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/bookings/{number}/payments", number)).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/bookings/{number}/cancel", number)).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/admin/bookings/{number}/cancel", number)).andExpect(status().isUnauthorized());
	}

	private ResultActions pay() throws Exception {
		return mockMvc.perform(
				post("/api/bookings/{number}/payments", booking.getBookingNumber()).header("X-API-Key", apiKey));
	}

	private ResultActions cancel() throws Exception {
		return mockMvc
			.perform(post("/api/bookings/{number}/cancel", booking.getBookingNumber()).header("X-API-Key", apiKey));
	}

	private ResultActions cancelByAdmin(String token) throws Exception {
		return mockMvc.perform(post("/admin/bookings/{number}/cancel", booking.getBookingNumber())
			.header("Authorization", "Bearer " + token));
	}

	private BookingStatus bookingStatus() {
		return bookingMapper.findByBookingNumber(booking.getBookingNumber()).orElseThrow().getStatus();
	}

	private List<String> payments() {
		return jdbcTemplate.queryForList(
				"SELECT CONCAT(status, ' ', amount, ' ', transaction_id) FROM payment WHERE booking_id = ? ORDER BY id",
				String.class, booking.getId());
	}

	private List<Integer> remaining() {
		return jdbcTemplate.queryForList(
				"SELECT remaining_quantity FROM room_stock WHERE room_type_id = ? ORDER BY stay_date", Integer.class,
				roomTypeId);
	}

	private long insertProperty(String name) {
		Property property = new Property(PREFIX + name, LocalDateTime.now(clock));
		propertyMapper.insert(property);
		return property.getId();
	}

	private String insertAdmin(String loginId, AdminRole role, Long propertyId) {
		AdminUser admin = new AdminUser(PREFIX + loginId, "unused", role, propertyId);
		adminUserMapper.insert(admin);
		return accessTokenIssuer.issueForAdmin(admin.getId()).accessToken();
	}
}
