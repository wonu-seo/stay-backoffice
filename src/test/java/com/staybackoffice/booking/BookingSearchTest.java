package com.staybackoffice.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.staybackoffice.auth.AccessTokenIssuer;
import com.staybackoffice.auth.AdminRole;
import com.staybackoffice.auth.AdminUser;
import com.staybackoffice.auth.AdminUserMapper;
import com.staybackoffice.property.Property;
import com.staybackoffice.property.PropertyMapper;
import com.staybackoffice.property.RoomType;
import com.staybackoffice.property.RoomTypeMapper;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class BookingSearchTest {

	private static final String PREFIX = "search-test-";
	private static final LocalDate DAY = LocalDate.of(2026, 3, 10);
	private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 3, 1, 9, 30, 15);
	private static final String LIST = "/admin/bookings";
	private static final String DOWNLOAD = "/admin/bookings/download";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PropertyMapper propertyMapper;

	@Autowired
	private RoomTypeMapper roomTypeMapper;

	@Autowired
	private BookingMapper bookingMapper;

	@Autowired
	private AdminUserMapper adminUserMapper;

	@Autowired
	private AccessTokenIssuer accessTokenIssuer;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private long propertyId;
	private long otherPropertyId;
	private long roomTypeId;
	private String first;
	private String second;
	private String third;
	private String other;
	private String operator;
	private String manager;

	@BeforeEach
	void setUp() {
		propertyId = insertProperty("own");
		otherPropertyId = insertProperty("other");
		roomTypeId = insertRoomType(propertyId);
		first = insertBooking(1, propertyId, roomTypeId, "=1+1", DAY, BookingStatus.CONFIRMED);
		second = insertBooking(2, propertyId, roomTypeId, "홍길동", DAY.plusDays(1), BookingStatus.PENDING);
		third = insertBooking(3, propertyId, roomTypeId, "홍길동", DAY.plusDays(2), BookingStatus.CONFIRMED);
		other = insertBooking(4, otherPropertyId, insertRoomType(otherPropertyId), "김철수", DAY,
				BookingStatus.CONFIRMED);
		operator = insertAdmin("operator", AdminRole.OPERATOR, null);
		manager = insertAdmin("manager", AdminRole.PROPERTY_MANAGER, propertyId);
	}

	@AfterEach
	void tearDown() {
		String properties = "(SELECT id FROM property WHERE name LIKE '" + PREFIX + "%')";
		jdbcTemplate.update("DELETE FROM admin_user WHERE login_id LIKE ?", PREFIX + "%");
		jdbcTemplate.update("DELETE FROM booking WHERE property_id IN " + properties);
		jdbcTemplate.update("DELETE FROM room_type WHERE property_id IN " + properties);
		jdbcTemplate.update("DELETE FROM property WHERE name LIKE ?", PREFIX + "%");
	}

	@Test
	void returnsNewestFirstWithNames() throws Exception {
		search(manager, "").andExpect(status().isOk())
			.andExpect(jsonPath("$.items[*].bookingNumber", contains(third, second, first)))
			.andExpect(jsonPath("$.totalCount").value(3))
			.andExpect(jsonPath("$.page").value(1))
			.andExpect(jsonPath("$.size").value(20))
			.andExpect(jsonPath("$.items[2].propertyId").value(propertyId))
			.andExpect(jsonPath("$.items[2].propertyName").value(PREFIX + "own"))
			.andExpect(jsonPath("$.items[2].roomTypeId").value(roomTypeId))
			.andExpect(jsonPath("$.items[2].roomTypeName").value("스탠다드"))
			.andExpect(jsonPath("$.items[2].guestName").value("=1+1"))
			.andExpect(jsonPath("$.items[2].checkIn").value("2026-03-10"))
			.andExpect(jsonPath("$.items[2].checkOut").value("2026-03-12"))
			.andExpect(jsonPath("$.items[2].status").value("CONFIRMED"))
			.andExpect(jsonPath("$.items[2].amount").value(200_000))
			.andExpect(jsonPath("$.items[2].createdAt").value("2026-03-01T09:30:15"));
	}

	@Test
	void downloadsSameBookingsAsSearch() throws Exception {
		assertBothReturn("", third, second, first);
		assertBothReturn("checkInFrom=2026-03-11", third, second);
		assertBothReturn("checkInTo=2026-03-11", second, first);
		assertBothReturn("checkInFrom=2026-03-11&checkInTo=2026-03-11", second);
		assertBothReturn("status=CONFIRMED", third, first);
		assertBothReturn("checkInFrom=2026-03-11&status=CONFIRMED", third);
		assertBothReturn("status=EXPIRED");
	}

	@Test
	void splitsPagesAndKeepsTotalCount() throws Exception {
		search(manager, "size=2").andExpect(jsonPath("$.items[*].bookingNumber", contains(third, second)))
			.andExpect(jsonPath("$.totalCount").value(3));
		search(manager, "size=2&page=2").andExpect(jsonPath("$.items[*].bookingNumber", contains(first)))
			.andExpect(jsonPath("$.totalCount").value(3));
		search(manager, "size=100&page=2147483647").andExpect(status().isOk())
			.andExpect(jsonPath("$.items", empty()));
	}

	@Test
	void writesTypedCells() throws Exception {
		Row row = download(manager, "").getLast();

		assertThat(row.getCell(1).getNumericCellValue()).isEqualTo(propertyId);
		assertThat(row.getCell(2).getStringCellValue()).isEqualTo(PREFIX + "own");
		assertThat(row.getCell(3).getNumericCellValue()).isEqualTo(roomTypeId);
		assertThat(row.getCell(4).getStringCellValue()).isEqualTo("스탠다드");
		assertThat(row.getCell(5).getCellType()).isEqualTo(CellType.STRING);
		assertThat(row.getCell(5).getStringCellValue()).isEqualTo("=1+1");
		assertThat(row.getCell(6).getLocalDateTimeCellValue()).isEqualTo(DAY.atStartOfDay());
		assertThat(row.getCell(7).getLocalDateTimeCellValue()).isEqualTo(DAY.plusDays(2).atStartOfDay());
		assertThat(row.getCell(8).getStringCellValue()).isEqualTo("확정");
		assertThat(row.getCell(9).getNumericCellValue()).isEqualTo(200_000);
		assertThat(row.getCell(10).getLocalDateTimeCellValue()).isEqualTo(CREATED_AT);
	}

	@Test
	void managerCannotReadOtherProperty() throws Exception {
		for (String path : List.of(LIST, DOWNLOAD)) {
			request(path, manager, "propertyId=" + otherPropertyId).andExpect(status().isForbidden());
			request(path, manager, "propertyId=" + propertyId).andExpect(status().isOk());
		}
	}

	@Test
	void operatorReadsAnyProperty() throws Exception {
		search(operator, "propertyId=" + otherPropertyId)
			.andExpect(jsonPath("$.items[*].bookingNumber", contains(other)));
		search(operator, "").andExpect(status().isOk())
			.andExpect(jsonPath("$.totalCount", greaterThanOrEqualTo(4)));
		assertThat(numbers(download(operator, "propertyId=" + otherPropertyId))).containsExactly(other);
	}

	@Test
	void rejectsInvalidParameters() throws Exception {
		for (String path : List.of(LIST, DOWNLOAD)) {
			request(path, manager, "checkInFrom=2026-03-12&checkInTo=2026-03-11").andExpect(status().isBadRequest());
			request(path, manager, "checkInFrom=20260312").andExpect(status().isBadRequest());
			request(path, manager, "status=UNKNOWN").andExpect(status().isBadRequest());
		}
		for (String query : List.of("page=0", "size=0", "size=101")) {
			search(manager, query).andExpect(status().isBadRequest());
		}
	}

	@Test
	void rejectsMissingToken() throws Exception {
		mockMvc.perform(get(LIST)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(DOWNLOAD)).andExpect(status().isUnauthorized());
	}

	private void assertBothReturn(String query, String... expected) throws Exception {
		search(manager, query).andExpect(status().isOk())
			.andExpect(jsonPath("$.items[*].bookingNumber", equalTo(List.of(expected))))
			.andExpect(jsonPath("$.totalCount").value(expected.length));
		assertThat(numbers(download(manager, query))).containsExactly(expected);
	}

	private ResultActions search(String token, String query) throws Exception {
		return request(LIST, token, query);
	}

	private List<Row> download(String token, String query) throws Exception {
		byte[] content = request(DOWNLOAD, token, query).andExpect(status().isOk())
			.andExpect(header().string("Content-Type",
					"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
			.andExpect(header().string("Content-Disposition", "attachment; filename=\"bookings.xlsx\""))
			.andReturn()
			.getResponse()
			.getContentAsByteArray();
		try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
			Sheet sheet = workbook.getSheetAt(0);
			assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("예약 번호");
			List<Row> rows = new ArrayList<>();
			sheet.forEach(rows::add);
			return rows.subList(1, rows.size());
		}
	}

	private List<String> numbers(List<Row> rows) {
		return rows.stream().map(row -> row.getCell(0).getStringCellValue()).toList();
	}

	private ResultActions request(String path, String token, String query) throws Exception {
		return mockMvc.perform(get(path + "?" + query).header("Authorization", "Bearer " + token));
	}

	private long insertProperty(String name) {
		Property property = new Property(PREFIX + name, CREATED_AT);
		propertyMapper.insert(property);
		return property.getId();
	}

	private long insertRoomType(long ownerId) {
		RoomType roomType = new RoomType(ownerId, "스탠다드", 100_000, CREATED_AT);
		roomTypeMapper.insert(roomType);
		return roomType.getId();
	}

	private String insertBooking(int sequence, long ownerId, long typeId, String guestName, LocalDate checkIn,
			BookingStatus status) {
		String number = "20000102-SRCH0" + sequence;
		Booking booking = new Booking(number, null, ownerId, typeId, guestName, checkIn, checkIn.plusDays(2), 200_000,
				CREATED_AT.plusMinutes(10), CREATED_AT);
		bookingMapper.insert(booking);
		bookingMapper.updateStatus(booking.getId(), status);
		return number;
	}

	private String insertAdmin(String loginId, AdminRole role, Long propertyId) {
		AdminUser admin = new AdminUser(PREFIX + loginId, "unused", role, propertyId);
		adminUserMapper.insert(admin);
		return accessTokenIssuer.issueForAdmin(admin.getId()).accessToken();
	}

}
