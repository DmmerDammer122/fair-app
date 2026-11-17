package com.fairapp.domain;

import java.time.LocalDateTime;
import java.util.Collection;

/**
 * What visitors are shown for a fair right now. Never stored: computed from the manual {@link FairStatus}
 * and the current time against each date's start time + duration, so it cannot go stale.
 */
public enum FairPhase {
	UPCOMING,
	HAPPENING_NOW,
	ENDED,
	POSTPONED,
	CANCELLED,
	CLOSED;

	/** Phase of one date slot at {@code now} (local India time). */
	public static FairPhase ofSlot(LocalDateTime startsAt, LocalDateTime endsAt, LocalDateTime now) {
		if (now.isBefore(startsAt)) {
			return UPCOMING;
		}
		return now.isBefore(endsAt) ? HAPPENING_NOW : ENDED;
	}

	/** Phase of a whole fair: a manual POSTPONED/CANCELLED/CLOSED wins, otherwise its dates decide. */
	public static FairPhase ofFair(FairStatus status, Collection<FairPhase> slotPhases) {
		switch (status) {
			case POSTPONED: return POSTPONED;
			case CANCELLED: return CANCELLED;
			case CLOSED: return CLOSED;
			default: break;
		}
		if (slotPhases.contains(HAPPENING_NOW)) {
			return HAPPENING_NOW;
		}
		return slotPhases.contains(UPCOMING) ? UPCOMING : ENDED;
	}
}
