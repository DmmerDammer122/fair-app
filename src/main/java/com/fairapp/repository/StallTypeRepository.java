package com.fairapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.StallType;

public interface StallTypeRepository extends JpaRepository<StallType, Long> {

	List<StallType> findByFairIdOrderByPricePaiseAscIdAsc(Long fairId);
}
