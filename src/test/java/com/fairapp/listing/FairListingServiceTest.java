package com.fairapp.listing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.fairapp.admin.AdminDtos.DateInput;
import com.fairapp.admin.AdminFairService;
import com.fairapp.admin.BadRequestException;
import com.fairapp.config.TimeConfig;
import com.fairapp.domain.FairPhase;
import com.fairapp.domain.FairSetting;
import com.fairapp.domain.VenueType;
import com.fairapp.domain.FairStatus;
import com.fairapp.domain.ImageType;
import com.fairapp.domain.LocationType;

import jakarta.persistence.EntityManager;
import com.fairapp.listing.ListingDtos.FairCard;
import com.fairapp.listing.ListingDtos.FairDetails;

/**
 * Runs against the local Docker database. Each test runs in a transaction that is rolled back,
 * so the sample data below never stays in the database.
 */
@SpringBootTest
@Transactional
class FairListingServiceTest {

	@Autowired
	FairListingService service;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	AdminFairService admin;

	@Autowired
	EntityManager entityManager;

	private long organizerId() {
		return id("SELECT id FROM organizers WHERE email = 'organiser-test@example.com'");
	}

	final LocalDate today = LocalDate.now();

	long exactVenueFair;   // published, exact venue, 5 days away
	long areaOnlyFair;     // published, area only, 2 days away
	long draftFair;        // draft: must never be shown
	long pastFair;         // published but already over: not in listing
	Set<Long> testFairIds;

	@BeforeEach
	void insertSampleData() {
		long organizer = id("""
				INSERT INTO organizers (name, email, phone, password_hash)
				VALUES ('Test Organiser', 'organiser-test@example.com', '+919876543210', 'x') RETURNING id""");
		long venue = id("""
				INSERT INTO venues (area_id, name, address_line, landmark, pincode, latitude, longitude)
				VALUES ((SELECT id FROM areas WHERE slug = 'indiranagar'), 'Test Grounds', '100 Feet Road',
				        'Near Metro', '560038', 12.971599, 77.640800) RETURNING id""");

		exactVenueFair = fair(organizer, "flea-market", "indiranagar", "EXACT_VENUE", venue, "PUBLISHED");
		areaOnlyFair = fair(organizer, "food-festival", "koramangala", "AREA_ONLY", null, "PUBLISHED");
		draftFair = fair(organizer, "flea-market", "indiranagar", "AREA_ONLY", null, "DRAFT");
		pastFair = fair(organizer, "flea-market", "indiranagar", "AREA_ONLY", null, "PUBLISHED");
		testFairIds = Set.of(exactVenueFair, areaOnlyFair, draftFair, pastFair);

		date(exactVenueFair, today.minusDays(10), "16:00", 300); // past date: ignored for "next date"
		date(exactVenueFair, today.plusDays(5), "16:00", 300);
		date(areaOnlyFair, today.plusDays(2), "11:00", 480);
		date(draftFair, today.plusDays(1), "10:00", 240);
		date(pastFair, today.minusDays(3), "10:00", 240);

		jdbc.update("""
				INSERT INTO stall_types (fair_id, name, size, price_paise, total_stalls, stalls_available, includes)
				VALUES (?, 'Food stall', '10x10 ft', 250000, 10, 3, 'Table, power point'),
				       (?, 'Craft table', '6x4 ft', 100000, 20, 5, 'Table, 2 chairs')""",
				exactVenueFair, exactVenueFair);
		jdbc.update("""
				INSERT INTO fair_contacts (fair_id, contact_name, role, phone, is_whatsapp, is_primary)
				VALUES (?, 'Setup Person', 'SETUP_COORDINATOR', '+918888877777', false, false),
				       (?, 'Main Organiser', 'ORGANIZER', '+919876543210', true, true)""",
				exactVenueFair, exactVenueFair);
		jdbc.update("""
				INSERT INTO fair_images (fair_id, image_type, url, thumbnail_url, sort_order)
				VALUES (?, 'COVER', 'https://img/cover.webp', 'https://img/cover-thumb.webp', 0),
				       (?, 'VENUE', 'https://img/venue.webp', null, 1),
				       (?, 'VENUE', 'https://img/secret-spot.webp', null, 0)""",
				exactVenueFair, exactVenueFair, areaOnlyFair);
	}

	@Test
	void listingShowsOnlyUpcomingPublishedFairsSoonestFirst() {
		List<FairCard> cards = ourCards(service.upcomingFairs("bengaluru", null, null));

		assertThat(cards).extracting(FairCard::id).containsExactly(areaOnlyFair, exactVenueFair);

		FairCard exact = cards.get(1);
		assertThat(exact.nextStartsAt()).isEqualTo(LocalDateTime.of(today.plusDays(5), LocalTime.of(16, 0)));
		assertThat(exact.stallsAvailable()).isEqualTo(8);
		assertThat(exact.coverThumbnailUrl()).isEqualTo("https://img/cover-thumb.webp");
		assertThat(exact.category().slug()).isEqualTo("flea-market");
		assertThat(exact.area().name()).isEqualTo("Indiranagar");
	}

	@Test
	void listingFiltersByCategoryAndArea() {
		assertThat(ourCards(service.upcomingFairs("bengaluru", "food-festival", null)))
				.extracting(FairCard::id).containsExactly(areaOnlyFair);
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, "indiranagar")))
				.extracting(FairCard::id).containsExactly(exactVenueFair);
		assertThat(ourCards(service.upcomingFairs("bengaluru", " ", "")))
				.hasSize(2); // blank filters behave like no filter
	}

	@Test
	void venueTypeAndSettingAreShownAndSettingCanBeFiltered() {
		admin.setPlace(exactVenueFair, VenueType.MALL, FairSetting.INDOOR);
		admin.setPlace(areaOnlyFair, VenueType.APARTMENT, FairSetting.BOTH);
		entityManager.flush();

		FairCard mall = ourCards(service.upcomingFairs("bengaluru", null, null)).stream()
				.filter(c -> c.id() == exactVenueFair).findFirst().orElseThrow();
		assertThat(mall.venueType()).isEqualTo(VenueType.MALL);
		assertThat(mall.setting()).isEqualTo(FairSetting.INDOOR);
		assertThat(service.fairDetails(areaOnlyFair).venueType()).isEqualTo(VenueType.APARTMENT);

		// "BOTH" matches either filter; INDOOR only matches indoor.
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null, null, FairSetting.INDOOR)))
				.extracting(FairCard::id).containsExactly(areaOnlyFair, exactVenueFair);
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null, null, FairSetting.OUTDOOR)))
				.extracting(FairCard::id).containsExactly(areaOnlyFair);

		admin.setPlace(areaOnlyFair, null, null); // cleared: no tag, matches neither filter
		entityManager.flush();
		assertThat(service.fairDetails(areaOnlyFair).setting()).isNull();
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null, null, FairSetting.OUTDOOR))).isEmpty();

		assertThat(FairListingService.settingFilter("Outdoor")).isEqualTo(FairSetting.OUTDOOR);
		assertThatThrownBy(() -> FairListingService.settingFilter("roof")).isInstanceOf(BadRequestException.class);
	}

	@Test
	void listingFiltersByDateWindow() {
		// Sample fairs are 2 and 5 days away: both in the next 7 days, neither today.
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null, DateWindow.WEEK)))
				.extracting(FairCard::id).containsExactly(areaOnlyFair, exactVenueFair);
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null, DateWindow.TODAY))).isEmpty();

		LocalDateTime soon = LocalDateTime.now(TimeConfig.FAIR_ZONE).plusMinutes(5).withSecond(0).withNano(0);
		if (soon.toLocalDate().equals(LocalDate.now(TimeConfig.FAIR_ZONE))) { // skip in the last minutes of the day
			long todayFair = fair(organizerId(), "night-market", "indiranagar", "AREA_ONLY", null, "PUBLISHED");
			jdbc.update("INSERT INTO fair_dates (fair_id, event_date, start_time, duration_minutes) VALUES (?, ?, ?, 60)",
					todayFair, soon.toLocalDate(), soon.toLocalTime());
			assertThat(service.upcomingFairs("bengaluru", null, null, DateWindow.TODAY))
					.extracting(FairCard::id).contains(todayFair).doesNotContain(areaOnlyFair, exactVenueFair);
		}
	}

	@Test
	void cityListCountsPublishedUpcomingFairs() {
		long listedAsOpen = service.upcomingFairs("bengaluru", null, null).stream()
				.filter(c -> c.phase() == FairPhase.UPCOMING || c.phase() == FairPhase.HAPPENING_NOW)
				.count();
		var bengaluru = service.activeCities().stream().filter(c -> c.slug().equals("bengaluru")).findFirst().orElseThrow();

		// Counts the 2 published sample fairs, but not the draft or the one already over.
		assertThat(bengaluru.upcomingFairCount()).isEqualTo(listedAsOpen).isGreaterThanOrEqualTo(2);
		assertThat(service.activeCities()).allSatisfy(c -> assertThat(c.upcomingFairCount()).isNotNull());
		assertThat(service.city("bengaluru").upcomingFairCount()).isNull(); // only filled in the list
	}

	@Test
	void exactVenueDetailsIncludeAddressMapStallsAndContacts() {
		FairDetails d = service.fairDetails(exactVenueFair);

		assertThat(d.locationType()).isEqualTo(LocationType.EXACT_VENUE);
		assertThat(d.venue()).isNotNull();
		assertThat(d.venue().pincode()).isEqualTo("560038");
		assertThat(d.venue().googleMapsUrl())
				.isEqualTo("https://www.google.com/maps/search/?api=1&query=12.971599,77.640800");
		assertThat(d.dates()).hasSize(2);
		assertThat(d.stalls()).extracting(s -> s.name()).containsExactly("Craft table", "Food stall");

		assertThat(d.contacts()).hasSize(2);
		assertThat(d.contacts().get(0).primary()).isTrue();
		assertThat(d.contacts().get(0).whatsappUrl()).isEqualTo("https://wa.me/919876543210");
		assertThat(d.contacts().get(0).callUrl()).isEqualTo("tel:+919876543210");
		assertThat(d.contacts().get(1).whatsappUrl()).isNull();

		assertThat(d.images()).extracting(i -> i.type()).containsExactly(ImageType.COVER, ImageType.VENUE);
	}

	@Test
	void areaOnlyDetailsHideVenueAndVenuePhotos() {
		FairDetails d = service.fairDetails(areaOnlyFair);

		assertThat(d.locationType()).isEqualTo(LocationType.AREA_ONLY);
		assertThat(d.venue()).isNull();
		assertThat(d.area().slug()).isEqualTo("koramangala");
		assertThat(d.images()).isEmpty(); // its VENUE photo must not leak the exact spot
	}

	@Test
	void draftFairsAndUnknownCitiesAreNotFound() {
		assertThatThrownBy(() -> service.fairDetails(draftFair)).isInstanceOf(NotFoundException.class);
		assertThatThrownBy(() -> service.fairDetails(-1L)).isInstanceOf(NotFoundException.class);
		assertThatThrownBy(() -> service.upcomingFairs("atlantis", null, null))
				.isInstanceOf(NotFoundException.class);
	}

	// ------------------------------------------------------------------ lifecycle (phase) tests

	@Test
	void fairHappeningNowIsListedFirstWithItsEndTime() {
		LocalDateTime start = LocalDateTime.now(TimeConfig.FAIR_ZONE).minusMinutes(60).withSecond(0).withNano(0);
		long live = fair(organizerId(), "night-market", "indiranagar", "AREA_ONLY", null, "PUBLISHED");
		jdbc.update("INSERT INTO fair_dates (fair_id, event_date, start_time, duration_minutes) VALUES (?, ?, ?, 180)",
				live, start.toLocalDate(), start.toLocalTime());

		List<FairCard> cards = service.upcomingFairs("bengaluru", null, null).stream()
				.filter(c -> c.id() == live || testFairIds.contains(c.id())).toList();

		assertThat(cards.get(0).id()).isEqualTo(live);
		assertThat(cards.get(0).phase()).isEqualTo(FairPhase.HAPPENING_NOW);
		assertThat(cards.get(0).happeningUntil()).isEqualTo(start.plusMinutes(180));
		assertThat(cards.get(1).phase()).isEqualTo(FairPhase.UPCOMING);
		assertThat(cards.get(1).happeningUntil()).isNull();

		assertThat(service.fairDetails(live).phase()).isEqualTo(FairPhase.HAPPENING_NOW);
		assertThat(service.homeFeed(24).happeningNow()).extracting(FairCard::id).contains(live);
		assertThat(service.homeFeed(24).upcoming()).extracting(FairCard::id).contains(areaOnlyFair, exactVenueFair);
	}

	@Test
	void endedFairLeavesTheListingButItsPageStillWorks() {
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null)))
				.extracting(FairCard::id).doesNotContain(pastFair);

		FairDetails ended = service.fairDetails(pastFair);
		assertThat(ended.phase()).isEqualTo(FairPhase.ENDED);
		assertThat(ended.dates()).allSatisfy(d -> assertThat(d.phase()).isEqualTo(FairPhase.ENDED));
	}

	@Test
	void manualStatusOverridesTheTimeBasedPhase() {
		admin.updateStatus(areaOnlyFair, FairStatus.POSTPONED, "Postponed due to rain");

		FairCard card = ourCards(service.upcomingFairs("bengaluru", null, null)).stream()
				.filter(c -> c.id() == areaOnlyFair).findFirst().orElseThrow();
		assertThat(card.phase()).isEqualTo(FairPhase.POSTPONED);
		assertThat(card.statusNote()).isEqualTo("Postponed due to rain");

		FairDetails details = service.fairDetails(areaOnlyFair);
		assertThat(details.status()).isEqualTo(FairStatus.POSTPONED);
		assertThat(details.phase()).isEqualTo(FairPhase.POSTPONED);

		// Postponed fairs are not "upcoming" on the home page
		assertThat(service.homeFeed(24).upcoming()).extracting(FairCard::id).doesNotContain(areaOnlyFair);

		admin.updateStatus(areaOnlyFair, FairStatus.PUBLISHED, "  ");
		assertThat(service.fairDetails(areaOnlyFair).phase()).isEqualTo(FairPhase.UPCOMING);
		assertThat(service.fairDetails(areaOnlyFair).statusNote()).isNull();
	}

	@Test
	void newDatesBringAnEndedFairBack() {
		admin.replaceDates(pastFair, List.of(
				new DateInput(today.plusDays(3), LocalTime.of(10, 0), 120),
				new DateInput(today.plusDays(4), LocalTime.of(10, 0), 120)));
		entityManager.flush();
		entityManager.clear(); // re-read so the database-generated start/end times are loaded

		FairDetails d = service.fairDetails(pastFair);
		assertThat(d.phase()).isEqualTo(FairPhase.UPCOMING);
		assertThat(d.dates()).hasSize(2);
		assertThat(d.dates().get(0).endsAt()).isEqualTo(LocalDateTime.of(today.plusDays(3), LocalTime.of(12, 0)));
		assertThat(ourCards(service.upcomingFairs("bengaluru", null, null)))
				.extracting(FairCard::id).contains(pastFair);
	}

	@Test
	void duplicateDatesAndUnknownFairsAreRejected() {
		var same = new DateInput(today.plusDays(3), LocalTime.of(10, 0), 120);
		assertThatThrownBy(() -> admin.replaceDates(pastFair, List.of(same, same)))
				.isInstanceOf(BadRequestException.class);
		assertThatThrownBy(() -> admin.updateStatus(-1L, FairStatus.CLOSED, null))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void ownerNoteIsShownAndLimitedTo30Words() {
		assertThat(service.fairDetails(exactVenueFair).ownerNote()).isNull();

		admin.setOwnerNote(exactVenueFair, "  Bring your own bags,\n and try the   filter coffee! ", "Ananya, organiser");
		var note = service.fairDetails(exactVenueFair).ownerNote();
		assertThat(note.text()).isEqualTo("Bring your own bags, and try the filter coffee!"); // spaces tidied
		assertThat(note.author()).isEqualTo("Ananya, organiser");
		assertThat(note.updatedAt()).isNotNull();

		String thirtyWords = "word ".repeat(30).trim();
		admin.setOwnerNote(exactVenueFair, thirtyWords, "Stall 4");
		assertThat(service.fairDetails(exactVenueFair).ownerNote().text()).isEqualTo(thirtyWords);

		assertThatThrownBy(() -> admin.setOwnerNote(exactVenueFair, thirtyWords + " extra", "Stall 4"))
				.isInstanceOf(BadRequestException.class).hasMessageContaining("31 words");
		assertThatThrownBy(() -> admin.setOwnerNote(exactVenueFair, "   ", "Stall 4"))
				.isInstanceOf(BadRequestException.class);

		admin.clearOwnerNote(exactVenueFair);
		assertThat(service.fairDetails(exactVenueFair).ownerNote()).isNull();
	}

	@Test
	void databaseAlsoRejectsNotesOver30Words() {
		String thirtyOne = "word ".repeat(31).trim();
		assertThatThrownBy(() -> jdbc.update("UPDATE fairs SET owner_note = ?, owner_note_author = 'x' WHERE id = ?",
				thirtyOne, exactVenueFair)).hasMessageContaining("chk_owner_note_max_30_words");
	}

	@Test
	void draftsAreVisibleOnlyThroughTheAdminView() {
		assertThat(service.fairDetailsForAdmin(draftFair).status()).isEqualTo(FairStatus.DRAFT);
	}

	@Test
	void fairsCannotUseAnAreaFromAnotherCity() {
		long otherCity = id("INSERT INTO cities (name, state, slug) VALUES ('Test City', 'Test', 'test-city') RETURNING id");
		long otherArea = id("INSERT INTO areas (city_id, name, slug) VALUES (?, 'Elsewhere', 'elsewhere') RETURNING id",
				otherCity);
		assertThatThrownBy(() -> jdbc.update("UPDATE fairs SET area_id = ? WHERE id = ?", otherArea, areaOnlyFair))
				.hasMessageContaining("fk_fairs_area_in_city");
	}

	@Test
	void cityIncludesLandmarkHeroImageWithCredit() {
		var city = service.city("bengaluru");
		assertThat(city.heroImage()).isNotNull();
		assertThat(city.heroImage().url()).startsWith("https://");
		assertThat(city.heroImage().credit()).contains("CC BY-SA");
	}

	@Test
	void referenceDataIsAvailable() {
		assertThat(service.activeCities()).extracting(c -> c.slug()).contains("bengaluru", "delhi", "jaipur");
		var jaipur = service.city("jaipur");
		assertThat(jaipur.nickname()).isEqualTo("The Pink City");
		assertThat(jaipur.theme().accent()).matches("#[0-9a-fA-F]{6}");
		assertThat(jaipur.heroImage().alt()).contains("Hawa Mahal");
		assertThat(service.areasOf("jaipur")).extracting(a -> a.slug()).contains("old-city", "amer");
		assertThat(service.city("bengaluru").theme()).isNotNull();
		assertThat(service.city("delhi").heroImage().alt()).contains("India Gate");
		assertThat(service.areasOf("delhi")).extracting(a -> a.slug()).contains("hauz-khas", "connaught-place");
		assertThat(service.areasOf("bengaluru")).hasSize(8);
		assertThat(service.fairCategories()).hasSize(12).first().extracting(c -> c.slug()).isEqualTo("flea-market");
	}

	/** Other fairs may exist in the dev database; only look at the ones this test created. */
	private List<FairCard> ourCards(List<FairCard> cards) {
		return cards.stream().filter(c -> testFairIds.contains(c.id())).toList();
	}

	private long fair(long organizer, String categorySlug, String areaSlug, String locationType, Long venue,
			String status) {
		return id("""
				INSERT INTO fairs (organizer_id, city_id, area_id, fair_category_id, title, location_type, venue_id, status)
				VALUES (?, (SELECT id FROM cities WHERE slug = 'bengaluru'),
				        (SELECT id FROM areas WHERE slug = ?),
				        (SELECT id FROM fair_categories WHERE slug = ?),
				        'Test fair', ?, ?, ?) RETURNING id""",
				organizer, areaSlug, categorySlug, locationType, venue, status);
	}

	private void date(long fairId, LocalDate date, String startTime, int minutes) {
		jdbc.update("INSERT INTO fair_dates (fair_id, event_date, start_time, duration_minutes) VALUES (?, ?, ?::time, ?)",
				fairId, date, startTime, minutes);
	}

	private long id(String sql, Object... args) {
		return jdbc.queryForObject(sql, Long.class, args);
	}
}
