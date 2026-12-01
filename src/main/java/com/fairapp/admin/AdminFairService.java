package com.fairapp.admin;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fairapp.domain.FairSetting;
import com.fairapp.domain.VenueType;
import com.fairapp.admin.AdminDtos.DateInput;
import com.fairapp.domain.Fair;
import com.fairapp.domain.FairDateSlot;
import com.fairapp.domain.FairStatus;
import com.fairapp.listing.NotFoundException;
import com.fairapp.repository.FairDateSlotRepository;
import com.fairapp.repository.FairRepository;

/** Manual updates by fair id: status (postponed, cancelled, closed...) and dates (start time + duration). */
@Service
@Transactional
public class AdminFairService {

	private final FairRepository fairs;
	private final FairDateSlotRepository dates;
	private final Clock clock;

	public AdminFairService(FairRepository fairs, FairDateSlotRepository dates, Clock clock) {
		this.fairs = fairs;
		this.dates = dates;
		this.clock = clock;
	}

	public void updateStatus(Long fairId, FairStatus status, String note) {
		require(fairId).changeStatus(status, note, OffsetDateTime.now(clock));
	}

	/** Maximum length of the owner's note, in words. */
	public static final int OWNER_NOTE_MAX_WORDS = 30;

	/** Sets the short message from the organiser or a stall owner (spaces tidied, max 30 words). */
	public void setOwnerNote(Long fairId, String note, String author) {
		String text = tidyOwnerNote(note);
		require(fairId).changeOwnerNote(text, author.trim(), OffsetDateTime.now(clock));
	}

	/** Tidies spaces and enforces the 30-word limit; returns the note to store. */
	static String tidyOwnerNote(String note) {
		String text = note == null ? "" : note.trim().replaceAll("\\s+", " ");
		if (text.isEmpty()) {
			throw new BadRequestException("Note must not be empty");
		}
		int words = text.split(" ").length;
		if (words > OWNER_NOTE_MAX_WORDS) {
			throw new BadRequestException(
					"Note is " + words + " words; the limit is " + OWNER_NOTE_MAX_WORDS + " words");
		}
		return text;
	}

	/** Sets the kind of place and indoor/outdoor (null clears). */
	public void setPlace(Long fairId, VenueType venueType, FairSetting setting) {
		require(fairId).changePlace(venueType, setting, OffsetDateTime.now(clock));
	}

	public void clearOwnerNote(Long fairId) {
		require(fairId).changeOwnerNote(null, null, OffsetDateTime.now(clock));
	}

	/** Replaces every date of the fair. Its phase (upcoming / happening now / ended) follows automatically. */
	public void replaceDates(Long fairId, List<DateInput> newDates) {
		Fair fair = require(fairId);

		requireUniqueDates(newDates);

		dates.deleteAllForFair(fairId);
		dates.saveAll(newDates.stream()
				.map(d -> new FairDateSlot(fair, d.eventDate(), d.startTime(), d.durationMinutes().shortValue()))
				.toList());
		fair.touch(OffsetDateTime.now(clock));
		fairs.save(fair);
	}

	/** Rejects the same date + start time given twice. */
	static void requireUniqueDates(List<DateInput> newDates) {
		Set<String> seen = new HashSet<>();
		for (DateInput d : newDates) {
			if (!seen.add(d.eventDate() + " " + d.startTime())) {
				throw new BadRequestException("Duplicate date and start time: " + d.eventDate() + " " + d.startTime());
			}
		}
	}

	private Fair require(Long fairId) {
		return fairs.findById(fairId).orElseThrow(() -> new NotFoundException("Fair " + fairId + " not found"));
	}
}
