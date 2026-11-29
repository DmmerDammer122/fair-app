package com.fairapp.admin;

/** Indian mobile numbers, stored as +91 followed by 10 digits starting 6-9 (e.g. +919845012345). */
final class Phones {

	private Phones() {
	}

	/** Accepts "98450 12345", "098450-12345", "+91 98450 12345" or "919845012345". */
	static String normalize(String input) {
		String digits = input == null ? "" : input.replaceAll("[\\s\\-().]", "");
		if (digits.startsWith("+")) {
			digits = digits.substring(1);
		}
		if (digits.length() == 11 && digits.startsWith("0")) {
			digits = digits.substring(1);
		}
		if (digits.length() == 12 && digits.startsWith("91")) {
			digits = digits.substring(2);
		}
		if (!digits.matches("[6-9][0-9]{9}")) {
			throw new BadRequestException("Phone '" + input + "' is not a valid Indian mobile number");
		}
		return "+91" + digits;
	}
}
