package com.fairapp.listing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

import com.fairapp.domain.ContactRole;
import com.fairapp.domain.FairPhase;
import com.fairapp.domain.FairSetting;
import com.fairapp.domain.VenueType;
import com.fairapp.domain.FairStatus;
import com.fairapp.domain.ImageType;
import com.fairapp.domain.LocationType;

/**
 * JSON shapes returned by the public listing API. Money is always in paise (₹1 = 100 paise).
 * Times without a zone (LocalDateTime/LocalTime) are local India time.
 */
public final class ListingDtos {

	private ListingDtos() {
	}

	/**
	 * nickname e.g. "The Pink City"; heroImage is a landmark photo; theme colours the city's pages.
	 * nickname, heroImage and theme are null when not set for a city.
	 * upcomingFairCount (published fairs on now or ahead) is only filled in the city list; null elsewhere.
	 */
	public record CityDto(String slug, String name, String state, String nickname, HeroImageDto heroImage,
			ThemeDto theme, Long upcomingFairCount) {
	}

	/** Short city reference used on fair cards. */
	public record CityRefDto(String slug, String name) {
	}

	/** Hex colours: page background, accent (buttons/highlights) and a soft accent tint (badges/cards). */
	public record ThemeDto(String background, String accent, String accentSoft) {
	}

	/** credit and sourceUrl must be shown with the image (most free photo licences require attribution). */
	public record HeroImageDto(String url, String alt, String credit, String sourceUrl) {
	}

	public record AreaDto(String slug, String name) {
	}

	public record CategoryDto(String slug, String name) {
	}

	/**
	 * A fair as shown on listing pages. phase is computed at request time (never stale);
	 * happeningUntil is set only when phase is HAPPENING_NOW.
	 */
	public record FairCard(
			Long id,
			String title,
			CityRefDto city,
			CategoryDto category,
			AreaDto area,
			LocationType locationType,
			int entryFeePaise,
			/** Null when not set. */
			VenueType venueType,
			/** Null when not set. */
			FairSetting setting,
			FairPhase phase,
			String statusNote,
			LocalDateTime nextStartsAt,
			LocalDateTime happeningUntil,
			long stallsAvailable,
			String coverThumbnailUrl) {
	}

	/** Home page feed across all cities. */
	public record HomeFeed(List<FairCard> happeningNow, List<FairCard> upcoming) {
	}

	/** Everything shown on a fair's details page. */
	public record FairDetails(
			Long id,
			String title,
			String description,
			CategoryDto category,
			CityDto city,
			AreaDto area,
			LocationType locationType,
			/** Null for AREA_ONLY fairs: only the area is published. */
			VenueDto venue,
			int entryFeePaise,
			/** Kind of place, e.g. MALL; null when not set. Shown for area-only fairs too (it reveals no address). */
			VenueType venueType,
			/** INDOOR / OUTDOOR / BOTH; null when not set. */
			FairSetting setting,
			/** Manual status set by the organiser/admin. */
			FairStatus status,
			/** What to show now: manual POSTPONED/CANCELLED/CLOSED, else UPCOMING/HAPPENING_NOW/ENDED from the dates. */
			FairPhase phase,
			String statusNote,
			OffsetDateTime statusUpdatedAt,
			/** When any detail of the listing last changed: helps visitors judge if it may be outdated. */
			OffsetDateTime lastUpdatedAt,
			/** Short personal message from the organiser or a stall owner; null if none. */
			OwnerNoteDto ownerNote,
			List<DateSlotDto> dates,
			List<StallDto> stalls,
			List<ContactDto> contacts,
			List<ImageDto> images) {
	}

	/** Up to 30 words, e.g. text "Bring your own bags!", author "Ananya, organiser". */
	public record OwnerNoteDto(String text, String author, OffsetDateTime updatedAt) {
	}

	public record VenueDto(
			String name,
			String addressLine,
			String landmark,
			String pincode,
			BigDecimal latitude,
			BigDecimal longitude,
			String googleMapsUrl) {
	}

	/** One date: phase is UPCOMING, HAPPENING_NOW or ENDED for this date alone. */
	public record DateSlotDto(LocalDate eventDate, LocalTime startTime, int durationMinutes, LocalDateTime endsAt,
			FairPhase phase) {
	}

	public record StallDto(
			String name,
			String size,
			int pricePaise,
			int totalStalls,
			int stallsAvailable,
			String includes) {
	}

	/** callUrl is a tel: link; whatsappUrl is a wa.me link, or null if the number isn't on WhatsApp. */
	public record ContactDto(
			String name,
			ContactRole role,
			String phone,
			String callUrl,
			String whatsappUrl,
			boolean primary) {
	}

	public record ImageDto(ImageType type, String url, String thumbnailUrl) {
	}
}
