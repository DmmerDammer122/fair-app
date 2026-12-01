package com.fairapp.domain;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fairs")
public class Fair {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organizer_id", nullable = false)
	private Organizer organizer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false)
	private City city;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "area_id", nullable = false)
	private Area area;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fair_category_id", nullable = false)
	private FairCategory category;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(columnDefinition = "text")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "location_type", nullable = false, length = 12)
	private LocationType locationType;

	/** Only set when {@link #locationType} is EXACT_VENUE (enforced by a DB check constraint). */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "venue_id")
	private Venue venue;

	@Column(name = "entry_fee_paise", nullable = false)
	private int entryFeePaise;

	/** Kind of place (mall, apartment, ...); null when not set. */
	@Enumerated(EnumType.STRING)
	@Column(name = "venue_type", length = 20)
	private VenueType venueType;

	/** Indoor / outdoor / both; null when not set. */
	@Enumerated(EnumType.STRING)
	@Column(length = 10)
	private FairSetting setting;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 12)
	private FairStatus status;

	/** Optional explanation shown with the status, e.g. "Postponed due to rain". */
	@Column(name = "status_note", length = 200)
	private String statusNote;

	@Column(name = "status_updated_at", nullable = false)
	private OffsetDateTime statusUpdatedAt;

	/** Short personal message (max 30 words) from the organiser or a stall owner. */
	@Column(name = "owner_note", length = 250)
	private String ownerNote;

	@Column(name = "owner_note_author", length = 80)
	private String ownerNoteAuthor;

	@Column(name = "owner_note_updated_at")
	private OffsetDateTime ownerNoteUpdatedAt;

	@Column(name = "created_at", nullable = false, insertable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	protected Fair() {
	}

	/** A new fair, created at the given time. */
	public Fair(Organizer organizer, City city, Area area, FairCategory category, String title, String description,
			LocationType locationType, Venue venue, int entryFeePaise, FairStatus status, OffsetDateTime createdAt) {
		this.statusUpdatedAt = createdAt;
		this.updatedAt = createdAt;
		this.organizer = organizer;
		this.city = city;
		this.area = area;
		this.category = category;
		this.title = title;
		this.description = description;
		this.locationType = locationType;
		this.venue = venue;
		this.entryFeePaise = entryFeePaise;
		this.status = status;
	}

	/** Manual status change (by id, from the admin API). */
	public void changeStatus(FairStatus newStatus, String note, OffsetDateTime at) {
		this.status = newStatus;
		this.statusNote = note == null || note.isBlank() ? null : note.trim();
		this.statusUpdatedAt = at;
		this.updatedAt = at;
	}

	/** Records that the listing's details (e.g. dates) were changed. */
	public void touch(OffsetDateTime at) {
		this.updatedAt = at;
	}

	/** Sets the owner's note (already validated), or clears it when note is null. */
	public void changeOwnerNote(String note, String author, OffsetDateTime at) {
		this.ownerNote = note;
		this.ownerNoteAuthor = note == null ? null : author;
		this.ownerNoteUpdatedAt = note == null ? null : at;
		this.updatedAt = at;
	}

	/** Sets (or clears, with null) the kind of place and indoor/outdoor setting. */
	public void changePlace(VenueType venueType, FairSetting setting, OffsetDateTime at) {
		this.venueType = venueType;
		this.setting = setting;
		this.updatedAt = at;
	}

	public VenueType getVenueType() { return venueType; }
	public FairSetting getSetting() { return setting; }
	public String getOwnerNote() { return ownerNote; }
	public String getOwnerNoteAuthor() { return ownerNoteAuthor; }
	public OffsetDateTime getOwnerNoteUpdatedAt() { return ownerNoteUpdatedAt; }
	public String getStatusNote() { return statusNote; }
	public OffsetDateTime getStatusUpdatedAt() { return statusUpdatedAt; }

	public Long getId() { return id; }
	public Organizer getOrganizer() { return organizer; }
	public City getCity() { return city; }
	public Area getArea() { return area; }
	public FairCategory getCategory() { return category; }
	public String getTitle() { return title; }
	public String getDescription() { return description; }
	public LocationType getLocationType() { return locationType; }
	public Venue getVenue() { return venue; }
	public int getEntryFeePaise() { return entryFeePaise; }
	public FairStatus getStatus() { return status; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
	public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
