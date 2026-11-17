package com.fairapp.domain;

/** Status set manually by an admin/organiser. Time-based state is separate: see {@link FairPhase}. */
public enum FairStatus {
	/** Not visible to the public. */
	DRAFT,
	/** Active: shown, and its phase follows the dates (upcoming / happening now / ended). */
	PUBLISHED,
	/** Shown with a "Postponed" label until new dates are set. */
	POSTPONED,
	/** Shown with a "Cancelled" label. */
	CANCELLED,
	/** Organiser closed it (e.g. ended early or stall bookings closed). */
	CLOSED
}
