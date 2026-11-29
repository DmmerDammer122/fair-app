package com.fairapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.FairCategory;

public interface FairCategoryRepository extends JpaRepository<FairCategory, Short> {

	List<FairCategory> findAllByOrderBySortOrderAsc();

	Optional<FairCategory> findBySlug(String slug);
}
