package com.fairapp.listing;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import com.fairapp.admin.BadRequestException;

/**
 * "When" filter on the city listing: a fair matches if any of its dates overlaps the window.
 * Windows are in local India time and never start before now.
 */
public enum DateWindow {
	/** From now until midnight. */
	TODAY("today"),
	/** The coming Saturday and Sunday (or the rest of this weekend, if it is the weekend now). */
	WEEKEND("weekend"),
	/** The next 7 days. */
	WEEK("week"),
	/** From now until the end of this calendar month. */
	MONTH("month");

	private final String slug;

	DateWindow(String slug) {
		this.slug = slug;
	}

	public String slug() {
		return slug;
	}

	/** [from, to): a date matches when it ends after {@code from} and starts before {@code to}. */
	public record Range(LocalDateTime from, LocalDateTime to) {
	}

	public Range rangeFrom(LocalDateTime now) {
		LocalDateTime midnight = now.toLocalDate().atStartOfDay();
		return switch (this) {
			case TODAY -> new Range(now, midnight.plusDays(1));
			case WEEKEND -> {
				DayOfWeek day = now.getDayOfWeek();
				boolean isWeekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
				LocalDateTime saturday = isWeekend ? now
						: midnight.with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
				LocalDateTime monday = midnight.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
				yield new Range(saturday, monday);
			}
			case WEEK -> new Range(now, now.plusDays(7));
			case MONTH -> new Range(now, midnight.with(TemporalAdjusters.firstDayOfNextMonth()));
		};
	}

	/** Null or blank means no date filter. Unknown values are rejected with a clear message. */
	public static DateWindow fromSlug(String slug) {
		if (slug == null || slug.isBlank()) {
			return null;
		}
		for (DateWindow w : values()) {
			if (w.slug.equalsIgnoreCase(slug.trim())) {
				return w;
			}
		}
		throw new BadRequestException("Unknown 'when' value '" + slug + "'; use today, weekend, week or month");
	}
}
