package com.fairapp.admin;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.fairapp.domain.FairSetting;
import com.fairapp.domain.VenueType;
import com.fairapp.domain.FairStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies for the admin API. */
public final class AdminDtos {

	private AdminDtos() {
	}

	/** e.g. {"status":"POSTPONED","note":"Postponed due to rain"} */
	public record StatusUpdate(@NotNull FairStatus status, @Size(max = 200) String note) {
	}

	/** Replaces ALL dates of a fair, e.g. {"dates":[{"eventDate":"2026-12-20","startTime":"16:00","durationMinutes":300}]} */
	public record DatesUpdate(@NotEmpty @Size(max = 31) List<@Valid DateInput> dates) {
	}

	/**
	 * Owner's message, max 30 words, e.g.
	 * {"note":"Bring your own bags, and try the filter coffee at stall 12!","author":"Ananya, organiser"}
	 */
	public record OwnerNoteUpdate(@NotBlank @Size(max = 250) String note, @NotBlank @Size(max = 80) String author) {
	}

	/** Kind of place and indoor/outdoor; send null (or leave out) to clear either one. */
	public record PlaceUpdate(VenueType venueType, FairSetting setting) {
	}

	/** One date: start time is local India time; duration is approximate, 30 minutes to 24 hours. */
	public record DateInput(
			@NotNull LocalDate eventDate,
			@NotNull LocalTime startTime,
			@NotNull @Min(30) @Max(1440) Integer durationMinutes) {
	}
}
