package com.fairapp.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.Organizer;

public interface OrganizerRepository extends JpaRepository<Organizer, Long> {

	Optional<Organizer> findByEmailIgnoreCase(String email);
}
