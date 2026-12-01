package com.fairapp.admin;

import java.math.BigDecimal;
import java.util.List;

import com.fairapp.admin.AdminDtos.DateInput;
import com.fairapp.admin.AdminDtos.OwnerNoteUpdate;
import com.fairapp.domain.ContactRole;
import com.fairapp.domain.FairSetting;
import com.fairapp.domain.FairStatus;
import com.fairapp.domain.VenueType;
import com.fairapp.domain.ImageType;
import com.fairapp.domain.LocationType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/admin/fairs: everything needed to list a new fair in one request.
 * City, area and category are given by slug (e.g. "bengaluru", "indiranagar", "flea-market").
 * Phone numbers may be written as "98450 12345", "+91 98450 12345" or "+919845012345".
 */
public record NewFairRequest(
		@NotBlank String city,
		@NotBlank String area,
		@NotBlank String category,
		@NotBlank @Size(max = 200) String title,
		@Size(max = 2000) String description,
		@NotNull LocationType locationType,
		@Valid VenueInput venue, // required for EXACT_VENUE, must be absent for AREA_ONLY
		@Min(0) Integer entryFeePaise, // default 0 = free entry
		FairStatus status, // default PUBLISHED; use DRAFT to prepare it hidden
		@NotNull @Valid OrganizerInput organizer,
		@NotEmpty @Size(max = 31) List<@Valid DateInput> dates,
		@NotEmpty @Size(max = 5) List<@Valid ContactInput> contacts,
		@Size(max = 10) List<@Valid StallInput> stalls,
		@Size(max = 12) List<@Valid ImageInput> images,
		@Valid OwnerNoteUpdate ownerNote,
		VenueType venueType, // optional: MALL, TECH_PARK, APARTMENT, BANQUET_HALL, OPEN_GROUND, ...
		FairSetting setting) { // optional: INDOOR, OUTDOOR or BOTH

	/** The person or group running the fair. If the email matches an existing organiser, that one is reused. */
	public record OrganizerInput(
			@NotBlank @Size(max = 100) String name,
			@Size(max = 150) String orgName,
			@Email @Size(max = 255) String email,
			@NotBlank String phone,
			@Size(max = 100) String instagram) {
	}

	/** Exact venue. Coordinates: right-click the spot in Google Maps and click the numbers to copy them. */
	public record VenueInput(
			@NotBlank @Size(max = 150) String name,
			@NotBlank @Size(max = 250) String addressLine,
			@Size(max = 150) String landmark,
			@NotBlank @Pattern(regexp = "[1-9][0-9]{5}", message = "must be a 6-digit pincode") String pincode,
			@NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
			@NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
			@Size(max = 500) String googleMapsUrl) {
	}

	/** A phone number visitors and vendors can call. Exactly one contact is primary (the first, if none is marked). */
	public record ContactInput(
			@NotBlank @Size(max = 100) String name,
			ContactRole role, // default ORGANIZER
			@NotBlank String phone,
			Boolean whatsapp, // default true
			Boolean primary) {
	}

	/** One kind of stall, e.g. "Standard 6x6 ft", Rs 1,500 = 150000 paise, 20 total, 8 still available. */
	public record StallInput(
			@NotBlank @Size(max = 100) String name,
			@Size(max = 30) String size,
			@NotNull @Min(0) Integer pricePaise,
			@NotNull @Min(1) Integer totalStalls,
			@NotNull @Min(0) Integer stallsAvailable,
			@Size(max = 250) String includes) {
	}

	/** A public https image link. At most one COVER (shown on the fair's card). */
	public record ImageInput(
			@NotNull ImageType type,
			@NotBlank @Size(max = 1000) String url,
			@Size(max = 1000) String thumbnailUrl) {
	}
}
