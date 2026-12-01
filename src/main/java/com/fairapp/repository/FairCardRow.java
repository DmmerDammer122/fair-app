package com.fairapp.repository;

import java.time.LocalDateTime;

/** One row of the listing query: everything a fair card needs. */
public interface FairCardRow {

	Long getId();

	String getTitle();

	String getCitySlug();

	String getCityName();

	String getCategoryName();

	String getCategorySlug();

	String getAreaName();

	String getAreaSlug();

	String getLocationType();

	Integer getEntryFeePaise();

	/** VenueType name, or null when not set. */
	String getVenueType();

	/** FairSetting name, or null when not set. */
	String getSetting();

	/** UPCOMING, HAPPENING_NOW, POSTPONED, CANCELLED or CLOSED (ended fairs are not listed). */
	String getPhase();

	String getStatusNote();

	/** Start of the next (or current) date. */
	LocalDateTime getNextStartsAt();

	/** When the current date ends, if the fair is happening now; otherwise null. */
	LocalDateTime getHappeningUntil();

	Long getStallsAvailable();

	String getCoverThumbnailUrl();
}
