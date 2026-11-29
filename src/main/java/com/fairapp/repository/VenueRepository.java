package com.fairapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.Venue;

public interface VenueRepository extends JpaRepository<Venue, Long> {
}
