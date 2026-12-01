package com.fairapp.listing;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fairapp.listing.ListingDtos.AreaDto;
import com.fairapp.listing.ListingDtos.CategoryDto;
import com.fairapp.listing.ListingDtos.CityDto;
import com.fairapp.listing.ListingDtos.FairCard;
import com.fairapp.listing.ListingDtos.FairDetails;
import com.fairapp.listing.ListingDtos.HomeFeed;

/** Public, read-only API used by the city listing page and the fair details page. */
@RestController
@RequestMapping("/api")
public class FairListingController {

	private final FairListingService service;

	public FairListingController(FairListingService service) {
		this.service = service;
	}

	@GetMapping("/cities")
	public List<CityDto> cities() {
		return service.activeCities();
	}

	@GetMapping("/cities/{citySlug}")
	public CityDto city(@PathVariable String citySlug) {
		return service.city(citySlug);
	}

	@GetMapping("/cities/{citySlug}/areas")
	public List<AreaDto> areas(@PathVariable String citySlug) {
		return service.areasOf(citySlug);
	}

	@GetMapping("/fair-categories")
	public List<CategoryDto> fairCategories() {
		return service.fairCategories();
	}

	/**
	 * e.g. GET /api/cities/bengaluru/fairs?category=flea-market&area=indiranagar&when=weekend&setting=outdoor
	 * when: today, weekend, week (next 7 days) or month (rest of this month); omit for all upcoming fairs.
	 * setting: indoor or outdoor (fairs held in both match either); omit for all.
	 */
	@GetMapping("/cities/{citySlug}/fairs")
	public List<FairCard> fairs(@PathVariable String citySlug,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) String area,
			@RequestParam(required = false) String when,
			@RequestParam(required = false) String setting) {
		return service.upcomingFairs(citySlug, category, area, DateWindow.fromSlug(when),
				FairListingService.settingFilter(setting));
	}

	/** Home page feed across all cities: fairs happening right now, and the next upcoming ones. */
	@GetMapping("/home")
	public HomeFeed home(@RequestParam(defaultValue = "6") int limit) {
		return service.homeFeed(Math.clamp(limit, 1, 24));
	}

	@GetMapping("/fairs/{id}")
	public FairDetails fair(@PathVariable Long id) {
		return service.fairDetails(id);
	}
}
