package com.fairapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.Area;

public interface AreaRepository extends JpaRepository<Area, Integer> {

	List<Area> findByCityIdOrderByName(Integer cityId);

	Optional<Area> findByCityIdAndSlug(Integer cityId, String slug);
}
