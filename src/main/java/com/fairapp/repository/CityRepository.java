package com.fairapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.City;

public interface CityRepository extends JpaRepository<City, Integer> {

	List<City> findByActiveTrueOrderByName();

	Optional<City> findBySlugAndActiveTrue(String slug);
}
