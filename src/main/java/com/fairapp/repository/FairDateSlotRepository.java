package com.fairapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fairapp.domain.FairDateSlot;

public interface FairDateSlotRepository extends JpaRepository<FairDateSlot, Long> {

	List<FairDateSlot> findByFairIdOrderByStartsAtAsc(Long fairId);

	/** Bulk delete, executed immediately (so new slots with the same date/time can be inserted afterwards). */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("DELETE FROM FairDateSlot d WHERE d.fair.id = :fairId")
	int deleteAllForFair(@Param("fairId") Long fairId);
}
