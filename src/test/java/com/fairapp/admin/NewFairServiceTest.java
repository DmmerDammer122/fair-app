package com.fairapp.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.fairapp.admin.AdminDtos.DateInput;
import com.fairapp.admin.AdminDtos.OwnerNoteUpdate;
import com.fairapp.admin.NewFairRequest.ContactInput;
import com.fairapp.admin.NewFairRequest.ImageInput;
import com.fairapp.admin.NewFairRequest.OrganizerInput;
import com.fairapp.admin.NewFairRequest.StallInput;
import com.fairapp.admin.NewFairRequest.VenueInput;
import com.fairapp.domain.ContactRole;
import com.fairapp.domain.FairSetting;
import com.fairapp.domain.VenueType;
import com.fairapp.domain.FairPhase;
import com.fairapp.domain.FairStatus;
import com.fairapp.domain.ImageType;
import com.fairapp.domain.LocationType;
import com.fairapp.listing.FairListingService;
import com.fairapp.listing.ListingDtos.FairDetails;

import jakarta.persistence.EntityManager;

/** Runs against the local Docker database; each test is rolled back, so nothing it creates is kept. */
@SpringBootTest
@Transactional
class NewFairServiceTest {

	@Autowired
	NewFairService newFairs;

	@Autowired
	FairListingService listing;

	@Autowired
	EntityManager entityManager;

	@Autowired
	JdbcTemplate jdbc;

	final LocalDate inFiveDays = LocalDate.now().plusDays(5);

	@Test
	void createsACompleteExactVenueFair() {
		long id = newFairs.create(new NewFairRequest("bengaluru", "indiranagar", "flea-market",
				"  Test Sunday Flea  ", "Vintage, vinyl and street food.", LocationType.EXACT_VENUE,
				venue(), 5000, null, organizer("Test@Example.com"),
				List.of(new DateInput(inFiveDays, LocalTime.of(11, 0), 360)),
				List.of(new ContactInput("Ananya", null, "98450 12345", null, null),
						new ContactInput("Ravi", ContactRole.SETUP_COORDINATOR, "+91 97400-11111", false, null)),
				List.of(new StallInput("Standard", "6x6 ft", 150000, 20, 8, "Table, 2 chairs")),
				List.of(new ImageInput(ImageType.COVER, "https://example.com/cover.jpg", null)),
				new OwnerNoteUpdate("Bring   your own bags!", "Ananya, organiser"), VenueType.OPEN_GROUND, FairSetting.OUTDOOR));

		FairDetails fair = reload(id);
		assertThat(fair.title()).isEqualTo("Test Sunday Flea");
		assertThat(fair.status()).isEqualTo(FairStatus.PUBLISHED);
		assertThat(fair.phase()).isEqualTo(FairPhase.UPCOMING);
		assertThat(fair.entryFeePaise()).isEqualTo(5000);
		assertThat(fair.venueType()).isEqualTo(VenueType.OPEN_GROUND);
		assertThat(fair.setting()).isEqualTo(FairSetting.OUTDOOR);
		assertThat(fair.venue().pincode()).isEqualTo("560038");
		assertThat(fair.dates()).singleElement().satisfies(d -> assertThat(d.endsAt())
				.isEqualTo(inFiveDays.atTime(17, 0)));
		assertThat(fair.contacts()).extracting(c -> c.phone()).containsExactly("+919845012345", "+919740011111");
		assertThat(fair.contacts().get(0).primary()).isTrue();
		assertThat(fair.contacts().get(1).whatsappUrl()).isNull();
		assertThat(fair.stalls()).singleElement().satisfies(s -> assertThat(s.stallsAvailable()).isEqualTo(8));
		assertThat(fair.images()).singleElement().satisfies(i -> assertThat(i.type()).isEqualTo(ImageType.COVER));
		assertThat(fair.ownerNote().text()).isEqualTo("Bring your own bags!");

		assertThat(listing.upcomingFairs("bengaluru", null, null)).anySatisfy(c -> assertThat(c.id()).isEqualTo(id));
		assertThat(jdbc.queryForObject("SELECT email FROM organizers o JOIN fairs f ON f.organizer_id = o.id WHERE f.id = ?",
				String.class, id)).isEqualTo("test@example.com");
	}

	@Test
	void areaOnlyFairWithDefaultsAndNoEmail() {
		long id = newFairs.create(minimal("jaipur", "c-scheme", LocationType.AREA_ONLY, null, FairStatus.DRAFT, null));

		FairDetails fair = reload(id);
		assertThat(fair.venue()).isNull();
		assertThat(fair.status()).isEqualTo(FairStatus.DRAFT);
		assertThat(fair.entryFeePaise()).isZero();
		assertThat(fair.contacts()).singleElement().satisfies(c -> {
			assertThat(c.primary()).isTrue();
			assertThat(c.role()).isEqualTo(ContactRole.ORGANIZER);
			assertThat(c.whatsappUrl()).isNotNull();
		});
		assertThat(listing.upcomingFairs("jaipur", null, null)).noneSatisfy(c -> assertThat(c.id()).isEqualTo(id));
	}

	@Test
	void reusesAnOrganiserWithTheSameEmail() {
		long first = newFairs.create(minimal("delhi", "saket", LocationType.AREA_ONLY, null, null, "same@example.com"));
		long second = newFairs.create(minimal("delhi", "dwarka", LocationType.AREA_ONLY, null, null, "SAME@example.com"));
		Long a = jdbc.queryForObject("SELECT organizer_id FROM fairs WHERE id = ?", Long.class, first);
		Long b = jdbc.queryForObject("SELECT organizer_id FROM fairs WHERE id = ?", Long.class, second);
		assertThat(a).isEqualTo(b);
	}

	@Test
	void rejectsInvalidRequestsWithAClearReason() {
		rejected(minimal("delhi", "indiranagar", LocationType.AREA_ONLY, null, null, null), "not in Delhi");
		rejected(minimal("mumbai", "bandra", LocationType.AREA_ONLY, null, null, null), "Unknown city");
		rejected(minimal("bengaluru", "indiranagar", LocationType.EXACT_VENUE, null, null, null), "needs a venue");
		rejected(minimal("bengaluru", "indiranagar", LocationType.AREA_ONLY, venue(), null, null), "must not have a venue");
		rejected(minimal("bengaluru", "indiranagar", LocationType.AREA_ONLY, null, FairStatus.CANCELLED, null),
				"PUBLISHED or DRAFT");

		rejected(with(List.of(new ContactInput("X", null, "12345", null, null)), null, null, null), "not a valid Indian mobile");
		rejected(with(List.of(new ContactInput("A", null, "9845012345", null, true),
				new ContactInput("B", null, "9845012346", null, true)), null, null, null), "Only one contact");
		rejected(with(null, List.of(new StallInput("Big", null, 100, 5, 6, null)), null, null), "cannot be more than total");
		rejected(with(null, null, List.of(new ImageInput(ImageType.COVER, "https://a.com/1.jpg", null),
				new ImageInput(ImageType.COVER, "https://a.com/2.jpg", null)), null), "Only one COVER");
		rejected(with(null, null, List.of(new ImageInput(ImageType.GALLERY, "http://a.com/1.jpg", null)), null),
				"https://");
		rejected(with(null, null, null, List.of(new DateInput(inFiveDays, LocalTime.NOON, 60),
				new DateInput(inFiveDays, LocalTime.NOON, 120))), "Duplicate date");
	}

	@Test
	void phoneNumbersAreNormalised() {
		assertThat(Phones.normalize("98450 12345")).isEqualTo("+919845012345");
		assertThat(Phones.normalize("098450-12345")).isEqualTo("+919845012345");
		assertThat(Phones.normalize("+91 (98450) 12345")).isEqualTo("+919845012345");
		assertThat(Phones.normalize("919845012345")).isEqualTo("+919845012345");
		assertThatThrownBy(() -> Phones.normalize("5845012345")).isInstanceOf(BadRequestException.class);
		assertThatThrownBy(() -> Phones.normalize("+1 415 555 0100")).isInstanceOf(BadRequestException.class);
	}

	private void rejected(NewFairRequest req, String reason) {
		assertThatThrownBy(() -> newFairs.create(req)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining(reason);
	}

	/** Reads the fair the way the API does, after the generated start/end columns are filled in. */
	private FairDetails reload(long id) {
		entityManager.flush();
		entityManager.clear();
		return listing.fairDetailsForAdmin(id);
	}

	private NewFairRequest minimal(String city, String area, LocationType type, VenueInput venue, FairStatus status,
			String email) {
		return new NewFairRequest(city, area, "handicraft", "Test Craft Mela", null, type, venue, null, status,
				organizer(email), List.of(new DateInput(inFiveDays, LocalTime.of(16, 0), 300)),
				List.of(new ContactInput("Meera", null, "9829012345", null, null)), null, null, null, null, null);
	}

	private NewFairRequest with(List<ContactInput> contacts, List<StallInput> stalls, List<ImageInput> images,
			List<DateInput> dates) {
		NewFairRequest base = minimal("bengaluru", "indiranagar", LocationType.AREA_ONLY, null, null, null);
		return new NewFairRequest(base.city(), base.area(), base.category(), base.title(), null, base.locationType(), null,
				null, null, base.organizer(), dates == null ? base.dates() : dates,
				contacts == null ? base.contacts() : contacts, stalls, images, null, null, null);
	}

	private static OrganizerInput organizer(String email) {
		return new OrganizerInput("Test Organiser", "Test Collective", email, "9876543210", "@testcollective");
	}

	private static VenueInput venue() {
		return new VenueInput("Test Grounds", "100 Feet Road", "Near metro", "560038", new BigDecimal("12.978400"),
				new BigDecimal("77.640800"), null);
	}
}
