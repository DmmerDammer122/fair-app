package com.fairapp.admin;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fairapp.admin.AdminDtos.DatesUpdate;
import com.fairapp.admin.AdminDtos.OwnerNoteUpdate;
import com.fairapp.admin.AdminDtos.PlaceUpdate;
import com.fairapp.admin.AdminDtos.StatusUpdate;
import com.fairapp.listing.FairListingService;
import com.fairapp.listing.ListingDtos.FairDetails;

import jakarta.validation.Valid;

/**
 * Admin API for keeping listings up to date. Every request needs the header  X-Admin-Key: <key>
 * (see AdminKeyInterceptor). Each call returns the fair's details as visitors will now see them.
 */
@RestController
@RequestMapping("/api/admin/fairs")
public class AdminFairController {

	private final AdminFairService admin;
	private final NewFairService newFairs;
	private final FairListingService listing;

	public AdminFairController(AdminFairService admin, NewFairService newFairs, FairListingService listing) {
		this.admin = admin;
		this.newFairs = newFairs;
		this.listing = listing;
	}

	/** Create a complete new fair. Returns 201 with the new fair's details; its id is in "id" and the Location header. */
	@PostMapping
	public ResponseEntity<FairDetails> create(@Valid @RequestBody NewFairRequest body) {
		long id = newFairs.create(body);
		return ResponseEntity.created(URI.create("/api/admin/fairs/" + id)).body(listing.fairDetailsForAdmin(id));
	}

	/** Current state of a fair, including drafts. */
	@GetMapping("/{id}")
	public FairDetails get(@PathVariable Long id) {
		return listing.fairDetailsForAdmin(id);
	}

	/** Set the manual status: PUBLISHED | POSTPONED | CANCELLED | CLOSED | DRAFT, with an optional note. */
	@PatchMapping("/{id}/status")
	public FairDetails updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdate body) {
		admin.updateStatus(id, body.status(), body.note());
		return listing.fairDetailsForAdmin(id);
	}

	/** Set the owner's short message (max 30 words) and who wrote it. */
	@PutMapping("/{id}/owner-note")
	public FairDetails setOwnerNote(@PathVariable Long id, @Valid @RequestBody OwnerNoteUpdate body) {
		admin.setOwnerNote(id, body.note(), body.author());
		return listing.fairDetailsForAdmin(id);
	}

	/** Remove the owner's message. */
	@DeleteMapping("/{id}/owner-note")
	public FairDetails clearOwnerNote(@PathVariable Long id) {
		admin.clearOwnerNote(id);
		return listing.fairDetailsForAdmin(id);
	}

	/** Set the kind of place (MALL, APARTMENT, ...) and INDOOR / OUTDOOR / BOTH. */
	@PutMapping("/{id}/place")
	public FairDetails setPlace(@PathVariable Long id, @RequestBody PlaceUpdate body) {
		admin.setPlace(id, body.venueType(), body.setting());
		return listing.fairDetailsForAdmin(id);
	}

	/** Replace all dates (date + start time + approximate duration). */
	@PutMapping("/{id}/dates")
	public FairDetails replaceDates(@PathVariable Long id, @Valid @RequestBody DatesUpdate body) {
		admin.replaceDates(id, body.dates());
		return listing.fairDetailsForAdmin(id); // separate read, so generated start/end times are fresh
	}
}
