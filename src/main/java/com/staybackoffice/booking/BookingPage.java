package com.staybackoffice.booking;

import java.util.List;

public record BookingPage(List<BookingListItem> items, int page, int size, long totalCount) {
}
