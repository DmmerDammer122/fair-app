package com.fairapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.FairImage;

public interface FairImageRepository extends JpaRepository<FairImage, Long> {

	List<FairImage> findByFairIdOrderBySortOrderAscIdAsc(Long fairId);
}
