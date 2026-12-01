package com.fairapp.listing;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fairapp.domain.Area;
import com.fairapp.domain.City;
import com.fairapp.domain.Fair;
import com.fairapp.domain.FairCategory;
import com.fairapp.domain.FairContact;
import com.fairapp.admin.BadRequestException;
import com.fairapp.domain.FairPhase;
import com.fairapp.domain.FairSetting;
import com.fairapp.domain.VenueType;
import com.fairapp.domain.FairStatus;
import com.fairapp.domain.ImageType;
import com.fairapp.domain.LocationType;
import com.fairapp.domain.Venue;
import com.fairapp.listing.ListingDtos.AreaDto;
import com.fairapp.listing.ListingDtos.CategoryDto;
import com.fairapp.listing.ListingDtos.CityDto;
import com.fairapp.listing.ListingDtos.CityRefDto;
import com.fairapp.listing.ListingDtos.HomeFeed;
import com.fairapp.listing.ListingDtos.ContactDto;
import com.fairapp.listing.ListingDtos.DateSlotDto;
import com.fairapp.listing.ListingDtos.FairCard;
import com.fairapp.listing.ListingDtos.FairDetails;
import com.fairapp.listing.ListingDtos.HeroImageDto;
import com.fairapp.listing.ListingDtos.ImageDto;
import com.fairapp.listing.ListingDtos.OwnerNoteDto;
import com.fairapp.listing.ListingDtos.StallDto;
import com.fairapp.listing.ListingDtos.ThemeDto;
import com.fairapp.listing.ListingDtos.VenueDto;
import com.fairapp.repository.AreaRepository;
import com.fairapp.repository.CityFairCount;
import com.fairapp.repository.CityRepository;
import com.fairapp.repository.FairCategoryRepository;
import com.fairapp.repository.FairContactRepository;
import com.fairapp.repository.FairDateSlotRepository;
import com.fairapp.repository.FairImageRepository;
import com.fairapp.repository.FairRepository;
import com.fairapp.repository.StallTypeRepository;

/** Read-only queries behind the public pages: city listing and fair details. */
@Service
@Transactional(readOnly = true)
public class FairListingService {

	private final CityRepository cities;
	private final AreaRepository areas;
	private final FairCategoryRepository categories;
	private final FairRepository fairs;
	private final FairDateSlotRepository dates;
	private final StallTypeRepository stalls;
	private final FairContactRepository contacts;
	private final FairImageRepository images;
	private final Clock clock;

	public FairListingService(CityRepository cities, AreaRepository areas, FairCategoryRepository categories,
			FairRepository fairs, FairDateSlotRepository dates, StallTypeRepository stalls,
			FairContactRepository contacts, FairImageRepository images, Clock clock) {
		this.clock = clock;
		this.cities = cities;
		this.areas = areas;
		this.categories = categories;
		this.fairs = fairs;
		this.dates = dates;
		this.stalls = stalls;
		this.contacts = contacts;
		this.images = images;
	}

	/** All live cities, each with how many fairs it has coming up (0 if none). */
	public List<CityDto> activeCities() {
		Map<String, Long> counts = fairs.countUpcomingByCity().stream()
				.collect(Collectors.toMap(CityFairCount::getCitySlug, CityFairCount::getFairCount));
		return cities.findByActiveTrueOrderByName().stream()
				.map(c -> toDto(c, counts.getOrDefault(c.getSlug(), 0L)))
				.toList();
	}

	public List<AreaDto> areasOf(String citySlug) {
		City city = requireCity(citySlug);
		return areas.findByCityIdOrderByName(city.getId()).stream().map(FairListingService::toDto).toList();
	}

	public List<CategoryDto> fairCategories() {
		return categories.findAllByOrderBySortOrderAsc().stream().map(FairListingService::toDto).toList();
	}

	/**
	 * Fairs in a city that are happening now or still have a date ahead (happening now first, then soonest).
	 * Ended fairs drop out automatically. Category and area filters are optional (null = all).
	 */
	public List<FairCard> upcomingFairs(String citySlug, String categorySlug, String areaSlug) {
		return upcomingFairs(citySlug, categorySlug, areaSlug, null);
	}

	/** Same as above, also keeping only fairs with a date in the given window (null = any date). */
	public List<FairCard> upcomingFairs(String citySlug, String categorySlug, String areaSlug, DateWindow when) {
		return upcomingFairs(citySlug, categorySlug, areaSlug, when, null);
	}

	/**
	 * Same as above, also filtering by setting: INDOOR or OUTDOOR (fairs set to BOTH match either; null = all).
	 */
	public List<FairCard> upcomingFairs(String citySlug, String categorySlug, String areaSlug, DateWindow when,
			FairSetting setting) {
		if (setting == FairSetting.BOTH) {
			throw new BadRequestException("Filter by 'indoor' or 'outdoor'; fairs held in both match either");
		}
		requireCity(citySlug);
		return cards(citySlug, blankToNull(categorySlug), blankToNull(areaSlug), when, setting);
	}

	/** "indoor" / "outdoor" from the query string; null or blank = no filter. */
	public static FairSetting settingFilter(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return switch (value.trim().toLowerCase()) {
			case "indoor" -> FairSetting.INDOOR;
			case "outdoor" -> FairSetting.OUTDOOR;
			default -> throw new BadRequestException("Unknown 'setting' value '" + value + "'; use indoor or outdoor");
		};
	}

	/** Home page: what's on right now and what's coming next, across all cities. */
	public HomeFeed homeFeed(int limit) {
		List<FairCard> all = cards(null, null, null, null, null);
		return new HomeFeed(
				all.stream().filter(c -> c.phase() == FairPhase.HAPPENING_NOW).limit(limit).toList(),
				all.stream().filter(c -> c.phase() == FairPhase.UPCOMING).limit(limit).toList());
	}

	/** Used as "no date filter": wider than any fair date. */
	private static final DateWindow.Range ANY_DATE = new DateWindow.Range(
			LocalDateTime.of(2000, 1, 1, 0, 0), LocalDateTime.of(9999, 1, 1, 0, 0));

	private List<FairCard> cards(String citySlug, String categorySlug, String areaSlug, DateWindow when,
			FairSetting setting) {
		DateWindow.Range range = when == null ? ANY_DATE : when.rangeFrom(LocalDateTime.now(clock));
		return fairs.findLiveAndUpcomingCards(citySlug, categorySlug, areaSlug,
				setting == null ? null : setting.name(), range.from(), range.to()).stream()
				.map(row -> new FairCard(
						row.getId(),
						row.getTitle(),
						new CityRefDto(row.getCitySlug(), row.getCityName()),
						new CategoryDto(row.getCategorySlug(), row.getCategoryName()),
						new AreaDto(row.getAreaSlug(), row.getAreaName()),
						LocationType.valueOf(row.getLocationType()),
						row.getEntryFeePaise(),
						row.getVenueType() == null ? null : VenueType.valueOf(row.getVenueType()),
						row.getSetting() == null ? null : FairSetting.valueOf(row.getSetting()),
						FairPhase.valueOf(row.getPhase()),
						row.getStatusNote(),
						row.getNextStartsAt(),
						row.getHappeningUntil(),
						row.getStallsAvailable(),
						row.getCoverThumbnailUrl()))
				.toList();
	}

	/**
	 * Full details of a visible fair (any status except DRAFT), including ended, postponed and cancelled ones,
	 * so old links still explain what happened.
	 */
	public FairDetails fairDetails(Long fairId) {
		Fair fair = fairs.findByIdAndStatusNot(fairId, FairStatus.DRAFT)
				.orElseThrow(() -> new NotFoundException("Fair " + fairId + " not found"));
		return details(fair);
	}

	/** Admin view: same as {@link #fairDetails} but also returns drafts. */
	public FairDetails fairDetailsForAdmin(Long fairId) {
		Fair fair = fairs.findWithDetailsById(fairId)
				.orElseThrow(() -> new NotFoundException("Fair " + fairId + " not found"));
		return details(fair);
	}

	private FairDetails details(Fair fair) {
		Long fairId = fair.getId();
		LocalDateTime now = LocalDateTime.now(clock);
		VenueDto venue = fair.getLocationType() == LocationType.EXACT_VENUE ? toDto(fair.getVenue()) : null;

		List<DateSlotDto> slots = dates.findByFairIdOrderByStartsAtAsc(fairId).stream()
				.map(d -> new DateSlotDto(d.getEventDate(), d.getStartTime(), d.getDurationMinutes(), d.getEndsAt(),
						FairPhase.ofSlot(d.getStartsAt(), d.getEndsAt(), now)))
				.toList();
		FairPhase phase = FairPhase.ofFair(fair.getStatus(), slots.stream().map(DateSlotDto::phase).toList());

		return new FairDetails(
				fair.getId(),
				fair.getTitle(),
				fair.getDescription(),
				toDto(fair.getCategory()),
				toDto(fair.getCity()),
				toDto(fair.getArea()),
				fair.getLocationType(),
				venue,
				fair.getEntryFeePaise(),
				fair.getVenueType(),
				fair.getSetting(),
				fair.getStatus(),
				phase,
				fair.getStatusNote(),
				fair.getStatusUpdatedAt(),
				fair.getUpdatedAt(),
				fair.getOwnerNote() == null ? null
						: new OwnerNoteDto(fair.getOwnerNote(), fair.getOwnerNoteAuthor(), fair.getOwnerNoteUpdatedAt()),
				slots,
				stalls.findByFairIdOrderByPricePaiseAscIdAsc(fairId).stream()
						.map(s -> new StallDto(s.getName(), s.getSize(), s.getPricePaise(), s.getTotalStalls(),
								s.getStallsAvailable(), s.getIncludes()))
						.toList(),
				contacts.findByFairIdOrderByPrimaryDescIdAsc(fairId).stream()
						.map(FairListingService::toDto)
						.toList(),
				images.findByFairIdOrderBySortOrderAscIdAsc(fairId).stream()
						// Venue photos can reveal the exact spot, so never show them for AREA_ONLY fairs.
						.filter(i -> fair.getLocationType() == LocationType.EXACT_VENUE
								|| i.getImageType() != ImageType.VENUE)
						.map(i -> new ImageDto(i.getImageType(), i.getUrl(), i.getThumbnailUrl()))
						.toList());
	}

	private City requireCity(String citySlug) {
		return cities.findBySlugAndActiveTrue(citySlug)
				.orElseThrow(() -> new NotFoundException("City '" + citySlug + "' not found"));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static CityDto toDto(City c) {
		return toDto(c, null);
	}

	private static CityDto toDto(City c, Long upcomingFairCount) {
		HeroImageDto hero = c.getHeroImageUrl() == null ? null
				: new HeroImageDto(c.getHeroImageUrl(), c.getHeroImageAlt(), c.getHeroImageCredit(),
						c.getHeroImageSource());
		ThemeDto theme = c.getThemeAccent() == null ? null
				: new ThemeDto(c.getThemeBackground(), c.getThemeAccent(), c.getThemeAccentSoft());
		return new CityDto(c.getSlug(), c.getName(), c.getState(), c.getNickname(), hero, theme, upcomingFairCount);
	}

	/** One city, for the city page header. */
	public CityDto city(String citySlug) {
		return toDto(requireCity(citySlug));
	}

	private static AreaDto toDto(Area a) {
		return new AreaDto(a.getSlug(), a.getName());
	}

	private static CategoryDto toDto(FairCategory c) {
		return new CategoryDto(c.getSlug(), c.getName());
	}

	private static VenueDto toDto(Venue v) {
		String mapsUrl = v.getGoogleMapsUrl() != null && !v.getGoogleMapsUrl().isBlank()
				? v.getGoogleMapsUrl()
				: "https://www.google.com/maps/search/?api=1&query="
						+ v.getLatitude().toPlainString() + "," + v.getLongitude().toPlainString();
		return new VenueDto(v.getName(), v.getAddressLine(), v.getLandmark(), v.getPincode(),
				v.getLatitude(), v.getLongitude(), mapsUrl);
	}

	private static ContactDto toDto(FairContact c) {
		String digits = c.getPhone().substring(1); // "+919876543210" -> "919876543210"
		return new ContactDto(c.getContactName(), c.getRole(), c.getPhone(),
				"tel:" + c.getPhone(),
				c.isWhatsapp() ? "https://wa.me/" + digits : null,
				c.isPrimary());
	}
}
