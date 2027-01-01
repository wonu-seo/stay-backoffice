package com.staybackoffice.booking;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.staybackoffice.auth.AdminPrincipal;
import com.staybackoffice.auth.AdminRole;
import com.staybackoffice.common.InvalidRequestException;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class BookingSearchServiceTest {

	private static final BookingSearchCondition NO_CONDITION = new BookingSearchCondition(null, null, null, null);

	private final BookingMapper bookingMapper = mock(BookingMapper.class);
	private final BookingSearchService service = new BookingSearchService(bookingMapper, new BookingExcelWriter());

	@Test
	void rejectsDownloadOverSheetLimitBeforeReadingRows() {
		when(bookingMapper.countByCondition(any())).thenReturn(1_048_576L);
		AdminPrincipal operator = new AdminPrincipal(1, "operator", AdminRole.OPERATOR, null);

		assertThatThrownBy(() -> service.createExcel(operator, NO_CONDITION))
			.isInstanceOf(InvalidRequestException.class);

		verify(bookingMapper, never()).findAllByCondition(any());
	}

	@Test
	void rejectsManagerWithoutProperty() {
		AdminPrincipal manager = new AdminPrincipal(1, "manager", AdminRole.PROPERTY_MANAGER, null);

		assertThatThrownBy(() -> service.search(manager, NO_CONDITION, 1, 20))
			.isInstanceOf(AccessDeniedException.class);

		verifyNoInteractions(bookingMapper);
	}

}
