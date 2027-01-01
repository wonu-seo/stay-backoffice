package com.staybackoffice.booking;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class BookingExcelWriter {

	static final int MAX_BOOKINGS = SpreadsheetVersion.EXCEL2007.getMaxRows() - 1;

	private static final String[] HEADERS = { "예약 번호", "숙소 번호", "숙소", "객실 타입 번호", "객실 타입", "예약자", "체크인",
			"체크아웃", "상태", "금액", "예약 일시" };
	private static final int WIDE_COLUMN_WIDTH = 20 * 256;

	public byte[] write(List<BookingListItem> bookings) {
		try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			Sheet sheet = workbook.createSheet("예약 목록");
			CellStyle dateStyle = createStyle(workbook, "yyyy-mm-dd");
			CellStyle dateTimeStyle = createStyle(workbook, "yyyy-mm-dd hh:mm:ss");
			for (int column : new int[] { 0, 6, 7, 10 }) {
				sheet.setColumnWidth(column, WIDE_COLUMN_WIDTH);
			}
			writeHeader(sheet.createRow(0));
			for (int i = 0; i < bookings.size(); i++) {
				writeBooking(sheet.createRow(i + 1), bookings.get(i), dateStyle, dateTimeStyle);
			}
			workbook.write(output);
			return output.toByteArray();
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private void writeHeader(Row row) {
		for (int column = 0; column < HEADERS.length; column++) {
			row.createCell(column).setCellValue(HEADERS[column]);
		}
	}

	private void writeBooking(Row row, BookingListItem booking, CellStyle dateStyle, CellStyle dateTimeStyle) {
		row.createCell(0).setCellValue(booking.bookingNumber());
		row.createCell(1).setCellValue(booking.propertyId());
		row.createCell(2).setCellValue(booking.propertyName());
		row.createCell(3).setCellValue(booking.roomTypeId());
		row.createCell(4).setCellValue(booking.roomTypeName());
		row.createCell(5).setCellValue(booking.guestName());
		createStyledCell(row, 6, dateStyle).setCellValue(booking.checkIn());
		createStyledCell(row, 7, dateStyle).setCellValue(booking.checkOut());
		row.createCell(8).setCellValue(statusLabel(booking.status()));
		row.createCell(9).setCellValue(booking.amount());
		createStyledCell(row, 10, dateTimeStyle).setCellValue(booking.createdAt());
	}

	private Cell createStyledCell(Row row, int column, CellStyle style) {
		Cell cell = row.createCell(column);
		cell.setCellStyle(style);
		return cell;
	}

	private CellStyle createStyle(Workbook workbook, String format) {
		CellStyle style = workbook.createCellStyle();
		style.setDataFormat(workbook.createDataFormat().getFormat(format));
		return style;
	}

	private String statusLabel(BookingStatus status) {
		return switch (status) {
			case PENDING -> "결제 대기";
			case CONFIRMED -> "확정";
			case CANCELED -> "취소";
			case EXPIRED -> "만료";
		};
	}

}
