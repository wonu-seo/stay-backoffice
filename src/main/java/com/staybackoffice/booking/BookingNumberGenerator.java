package com.staybackoffice.booking;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

@Component
public class BookingNumberGenerator {

	private static final String CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
	private static final int RANDOM_LENGTH = 6;

	private final SecureRandom random = new SecureRandom();

	public String generate(LocalDate createdDate) {
		StringBuilder number = new StringBuilder(createdDate.format(DateTimeFormatter.BASIC_ISO_DATE)).append('-');
		for (int i = 0; i < RANDOM_LENGTH; i++) {
			number.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
		}
		return number.toString();
	}

}
