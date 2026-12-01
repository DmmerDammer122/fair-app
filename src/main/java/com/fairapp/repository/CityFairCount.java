package com.fairapp.repository;

/** Number of published fairs in a city that are on now or still have a date ahead. */
public interface CityFairCount {

	String getCitySlug();

	Long getFairCount();
}
