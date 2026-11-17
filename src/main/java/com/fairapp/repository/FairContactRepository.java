package com.fairapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fairapp.domain.FairContact;

public interface FairContactRepository extends JpaRepository<FairContact, Long> {

	/** Primary contact first. */
	List<FairContact> findByFairIdOrderByPrimaryDescIdAsc(Long fairId);
}
