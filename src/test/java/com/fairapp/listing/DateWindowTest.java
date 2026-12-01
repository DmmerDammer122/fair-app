package com.fairapp.listing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.fairapp.admin.BadRequestException;

class DateWindowTest {

	// 2026-12-02 is a Wednesday.
	final LocalDateTime wednesday = LocalDateTime.of(2026, 12, 2, 15, 30);

	@Test
	void todayRunsFromNowToMidnight() {
		assertThat(DateWindow.TODAY.rangeFrom(wednesday)).isEqualTo(
				new DateWindow.Range(wednesday, LocalDateTime.of(2026, 12, 3, 0, 0)));
	}

	@Test
	void weekendOnAWeekdayIsTheComingSaturdayAndSunday() {
		assertThat(DateWindow.WEEKEND.rangeFrom(wednesday)).isEqualTo(new DateWindow.Range(
				LocalDateTime.of(2026, 12, 5, 0, 0), LocalDateTime.of(2026, 12, 7, 0, 0)));
	}

	@Test
	void weekendDuringTheWeekendIsTheRestOfIt() {
		LocalDateTime saturdayNoon = LocalDateTime.of(2026, 12, 5, 12, 0);
		LocalDateTime sundayNoon = LocalDateTime.of(2026, 12, 6, 12, 0);
		LocalDateTime monday = LocalDateTime.of(2026, 12, 7, 0, 0);

		assertThat(DateWindow.WEEKEND.rangeFrom(saturdayNoon)).isEqualTo(new DateWindow.Range(saturdayNoon, monday));
		assertThat(DateWindow.WEEKEND.rangeFrom(sundayNoon)).isEqualTo(new DateWindow.Range(sundayNoon, monday));
	}

	@Test
	void weekIsTheNextSevenDaysAndMonthEndsAtTheMonthEnd() {
		assertThat(DateWindow.WEEK.rangeFrom(wednesday).to()).isEqualTo(wednesday.plusDays(7));
		assertThat(DateWindow.MONTH.rangeFrom(wednesday).to()).isEqualTo(LocalDateTime.of(2027, 1, 1, 0, 0));
	}

	@Test
	void slugsAreParsedAndUnknownOnesRejected() {
		assertThat(DateWindow.fromSlug("weekend")).isEqualTo(DateWindow.WEEKEND);
		assertThat(DateWindow.fromSlug(" Today ")).isEqualTo(DateWindow.TODAY);
		assertThat(DateWindow.fromSlug(null)).isNull();
		assertThat(DateWindow.fromSlug("")).isNull();
		assertThatThrownBy(() -> DateWindow.fromSlug("yesterday")).isInstanceOf(BadRequestException.class);
	}
}
