package com.fairapp.listing;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fairapp.domain.Area;
import com.fairapp.domain.City;
import com.fairapp.domain.Fair;
import com.fairapp.domain.FairCategory;
import com.fairapp.domain.FairContact;
import com.fairapp.domain.FairPhase;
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

	public List<CityDto> activeCities() {
		return cities.findByActiveTrueOrderByName().stream().map(FairListingService::toDto).toList();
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
		requireCity(citySlug);
		return cards(citySlug, blankToNull(categorySlug), blankToNull(areaSlug));
	}

	/** Home page: what's on right now and what's coming next, across all cities. */
	public HomeFeed homeFeed(int limit) {
		List<FairCard> all = cards(null, null, null);
		return new HomeFeed(
				all.stream().filter(c -> c.phase() == FairPhase.HAPPENING_NOW).limit(limit).toList(),
				all.stream().filter(c -> c.phase() == FairPhase.UPCOMING).limit(limit).toList());
	}

	private List<FairCard> cards(String citySlug, String categorySlug, String areaSlug) {
		return fairs.findLiveAndUpcomingCards(citySlug, categorySlug, areaSlug).stream()
				.map(row -> new FairCard(
						row.getId(),
						row.getTitle(),
						new CityRefDto(row.getCitySlug(), row.getCityName()),
						new CategoryDto(row.getCategorySlug(), row.getCategoryName()),
						new AreaDto(row.getAreaSlug(), row.getAreaName()),
						LocationType.valueOf(row.getLocationType()),
						row.getEntryFeePaise(),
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
		HeroImageDto hero = c.getHeroImageUrl() == null ? null
				: new HeroImageDto(c.getHeroImageUrl(), c.getHeroImageAlt(), c.getHeroImageCredit(),
						c.getHeroImageSource());
		ThemeDto theme = c.getThemeAccent() == null ? null
				: new ThemeDto(c.getThemeBackground(), c.getThemeAccent(), c.getThemeAccentSoft());
		return new CityDto(c.getSlug(), c.getName(), c.getState(), c.getNickname(), hero, theme);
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
