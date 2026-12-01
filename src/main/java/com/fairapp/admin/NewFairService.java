package com.fairapp.admin;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fairapp.admin.NewFairRequest.ContactInput;
import com.fairapp.admin.NewFairRequest.ImageInput;
import com.fairapp.admin.NewFairRequest.OrganizerInput;
import com.fairapp.admin.NewFairRequest.StallInput;
import com.fairapp.admin.NewFairRequest.VenueInput;
import com.fairapp.domain.Area;
import com.fairapp.domain.City;
import com.fairapp.domain.ContactRole;
import com.fairapp.domain.Fair;
import com.fairapp.domain.FairCategory;
import com.fairapp.domain.FairContact;
import com.fairapp.domain.FairDateSlot;
import com.fairapp.domain.FairImage;
import com.fairapp.domain.FairStatus;
import com.fairapp.domain.ImageType;
import com.fairapp.domain.LocationType;
import com.fairapp.domain.Organizer;
import com.fairapp.domain.StallType;
import com.fairapp.domain.Venue;
import com.fairapp.repository.AreaRepository;
import com.fairapp.repository.CityRepository;
import com.fairapp.repository.FairCategoryRepository;
import com.fairapp.repository.FairContactRepository;
import com.fairapp.repository.FairDateSlotRepository;
import com.fairapp.repository.FairImageRepository;
import com.fairapp.repository.FairRepository;
import com.fairapp.repository.OrganizerRepository;
import com.fairapp.repository.StallTypeRepository;
import com.fairapp.repository.VenueRepository;

/**
 * Creates a complete fair (organiser, venue, dates, stalls, contacts, images, owner's note) in one transaction:
 * either everything is saved or, on any problem, nothing is.
 */
@Service
@Transactional
public class NewFairService {

	private final CityRepository cities;
	private final AreaRepository areas;
	private final FairCategoryRepository categories;
	private final OrganizerRepository organizers;
	private final VenueRepository venues;
	private final FairRepository fairs;
	private final FairDateSlotRepository dates;
	private final StallTypeRepository stalls;
	private final FairContactRepository contacts;
	private final FairImageRepository images;
	private final Clock clock;

	public NewFairService(CityRepository cities, AreaRepository areas, FairCategoryRepository categories,
			OrganizerRepository organizers, VenueRepository venues, FairRepository fairs, FairDateSlotRepository dates,
			StallTypeRepository stalls, FairContactRepository contacts, FairImageRepository images, Clock clock) {
		this.cities = cities;
		this.areas = areas;
		this.categories = categories;
		this.organizers = organizers;
		this.venues = venues;
		this.fairs = fairs;
		this.dates = dates;
		this.stalls = stalls;
		this.contacts = contacts;
		this.images = images;
		this.clock = clock;
	}

	/** Returns the new fair's id. */
	public long create(NewFairRequest req) {
		City city = cities.findBySlugAndActiveTrue(req.city().trim())
				.orElseThrow(() -> new BadRequestException("Unknown city: " + req.city()));
		Area area = areas.findByCityIdAndSlug(city.getId(), req.area().trim())
				.orElseThrow(() -> new BadRequestException("Area '" + req.area() + "' is not in " + city.getName()));
		FairCategory category = categories.findBySlug(req.category().trim())
				.orElseThrow(() -> new BadRequestException("Unknown category: " + req.category()));

		FairStatus status = req.status() == null ? FairStatus.PUBLISHED : req.status();
		if (status != FairStatus.PUBLISHED && status != FairStatus.DRAFT) {
			throw new BadRequestException("A new fair must be PUBLISHED or DRAFT; change the status afterwards if needed");
		}
		AdminFairService.requireUniqueDates(req.dates());
		checkStalls(req.stalls());
		checkImages(req.images());
		List<ContactInput> contactInputs = req.contacts();
		int primaryIndex = primaryContactIndex(contactInputs);
		List<String> contactPhones = contactInputs.stream().map(c -> Phones.normalize(c.phone())).toList();
		String organizerPhone = Phones.normalize(req.organizer().phone());
		String ownerNote = req.ownerNote() == null ? null : AdminFairService.tidyOwnerNote(req.ownerNote().note());

		Venue venue = venueFor(req.locationType(), req.venue(), area);
		Organizer organizer = organizerFor(req.organizer(), organizerPhone);

		Fair fair = fairs.save(new Fair(organizer, city, area, category, req.title().trim(), blankToNull(req.description()),
				req.locationType(), venue, req.entryFeePaise() == null ? 0 : req.entryFeePaise(), status, OffsetDateTime.now(clock)));
		fair.changePlace(req.venueType(), req.setting(), fair.getUpdatedAt());

		dates.saveAll(req.dates().stream()
				.map(d -> new FairDateSlot(fair, d.eventDate(), d.startTime(), d.durationMinutes().shortValue()))
				.toList());

		List<FairContact> newContacts = new ArrayList<>();
		for (int i = 0; i < contactInputs.size(); i++) {
			ContactInput c = contactInputs.get(i);
			newContacts.add(new FairContact(fair, c.name().trim(), c.role() == null ? ContactRole.ORGANIZER : c.role(),
					contactPhones.get(i), c.whatsapp() == null || c.whatsapp(), i == primaryIndex));
		}
		contacts.saveAll(newContacts);

		if (req.stalls() != null) {
			stalls.saveAll(req.stalls().stream()
					.map(s -> new StallType(fair, s.name().trim(), blankToNull(s.size()), s.pricePaise(), s.totalStalls(),
							s.stallsAvailable(), blankToNull(s.includes())))
					.toList());
		}
		if (req.images() != null) {
			List<FairImage> newImages = new ArrayList<>();
			for (int i = 0; i < req.images().size(); i++) {
				ImageInput img = req.images().get(i);
				newImages.add(new FairImage(fair, img.type(), img.url().trim(), blankToNull(img.thumbnailUrl()), (short) i));
			}
			images.saveAll(newImages);
		}
		if (ownerNote != null) {
			fair.changeOwnerNote(ownerNote, req.ownerNote().author().trim(), OffsetDateTime.now(clock));
		}
		return fair.getId();
	}

	private Venue venueFor(LocationType type, VenueInput v, Area area) {
		if (type == LocationType.AREA_ONLY) {
			if (v != null) {
				throw new BadRequestException("An AREA_ONLY fair must not have a venue; use EXACT_VENUE to show the address");
			}
			return null;
		}
		if (v == null) {
			throw new BadRequestException("An EXACT_VENUE fair needs a venue (name, address, pincode, latitude, longitude)");
		}
		if (v.googleMapsUrl() != null && !v.googleMapsUrl().isBlank()) {
			requireHttps("venue.googleMapsUrl", v.googleMapsUrl());
		}
		return venues.save(new Venue(area, v.name().trim(), v.addressLine().trim(), blankToNull(v.landmark()),
				v.pincode(), v.latitude(), v.longitude(), blankToNull(v.googleMapsUrl())));
	}

	/** Reuses the organiser with the same email; otherwise adds a new one (no login yet). */
	private Organizer organizerFor(OrganizerInput o, String phone) {
		String email = blankToNull(o.email());
		if (email != null) {
			email = email.toLowerCase(Locale.ROOT);
			var existing = organizers.findByEmailIgnoreCase(email);
			if (existing.isPresent()) {
				return existing.get();
			}
		}
		return organizers.save(new Organizer(o.name().trim(), blankToNull(o.orgName()), email, phone,
				blankToNull(o.instagram())));
	}

	private static int primaryContactIndex(List<ContactInput> list) {
		int primary = -1;
		for (int i = 0; i < list.size(); i++) {
			if (Boolean.TRUE.equals(list.get(i).primary())) {
				if (primary >= 0) {
					throw new BadRequestException("Only one contact can be primary");
				}
				primary = i;
			}
		}
		return primary >= 0 ? primary : 0;
	}

	private static void checkStalls(List<StallInput> list) {
		if (list == null) {
			return;
		}
		for (StallInput s : list) {
			if (s.stallsAvailable() > s.totalStalls()) {
				throw new BadRequestException("Stall '" + s.name() + "': available (" + s.stallsAvailable()
						+ ") cannot be more than total (" + s.totalStalls() + ")");
			}
		}
	}

	private static void checkImages(List<ImageInput> list) {
		if (list == null) {
			return;
		}
		long covers = list.stream().filter(i -> i.type() == ImageType.COVER).count();
		if (covers > 1) {
			throw new BadRequestException("Only one COVER image is allowed");
		}
		for (ImageInput i : list) {
			requireHttps("image url", i.url());
			if (i.thumbnailUrl() != null && !i.thumbnailUrl().isBlank()) {
				requireHttps("image thumbnailUrl", i.thumbnailUrl());
			}
		}
	}

	private static void requireHttps(String field, String url) {
		if (!url.trim().startsWith("https://")) {
			throw new BadRequestException(field + " must be an https:// link");
		}
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}
}
