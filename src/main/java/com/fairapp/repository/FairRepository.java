package com.fairapp.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fairapp.domain.Fair;
import com.fairapp.domain.FairStatus;

public interface FairRepository extends JpaRepository<Fair, Long> {

	/**
	 * Visible fairs that are happening now or still have a date ahead, happening-now first, then soonest.
	 * The phase is computed here from the current India time, so it is never stale.
	 * Every filter is optional (null = all): city, category, area, setting ('INDOOR' or 'OUTDOOR'; fairs set to
	 * 'BOTH' match either; fairs with no setting match neither). windowFrom/windowTo keep only fairs with a
	 * date overlapping that time range (pass a very wide range for no date filter).
	 */
	@Query(nativeQuery = true, value = """
			WITH clock AS (SELECT (now() AT TIME ZONE 'Asia/Kolkata')::timestamp AS now_local)
			SELECT f.id                AS id,
			       f.title             AS title,
			       c.slug              AS citySlug,
			       c.name              AS cityName,
			       fc.name             AS categoryName,
			       fc.slug             AS categorySlug,
			       a.name              AS areaName,
			       a.slug              AS areaSlug,
			       f.location_type     AS locationType,
			       f.entry_fee_paise   AS entryFeePaise,
			       f.venue_type        AS venueType,
			       f.setting           AS setting,
			       CASE WHEN f.status IN ('POSTPONED', 'CANCELLED', 'CLOSED') THEN f.status
			            WHEN bool_or(fd.starts_at <= clock.now_local) THEN 'HAPPENING_NOW'
			            ELSE 'UPCOMING' END                                       AS phase,
			       f.status_note       AS statusNote,
			       MIN(fd.starts_at)   AS nextStartsAt,
			       MIN(fd.ends_at) FILTER (WHERE fd.starts_at <= clock.now_local) AS happeningUntil,
			       (SELECT COALESCE(SUM(st.stalls_available), 0)
			          FROM stall_types st WHERE st.fair_id = f.id) AS stallsAvailable,
			       img.thumbnail_url   AS coverThumbnailUrl
			FROM fairs f
			CROSS JOIN clock
			JOIN cities c           ON c.id  = f.city_id
			JOIN fair_categories fc ON fc.id = f.fair_category_id
			JOIN areas a            ON a.id  = f.area_id
			JOIN fair_dates fd      ON fd.fair_id = f.id AND fd.ends_at > clock.now_local
			LEFT JOIN fair_images img ON img.fair_id = f.id AND img.image_type = 'COVER'
			WHERE c.is_active
			  AND f.status IN ('PUBLISHED', 'POSTPONED', 'CANCELLED', 'CLOSED')
			  AND (CAST(:citySlug AS text) IS NULL OR c.slug = CAST(:citySlug AS text))
			  AND (CAST(:categorySlug AS text) IS NULL OR fc.slug = CAST(:categorySlug AS text))
			  AND (CAST(:areaSlug AS text) IS NULL OR a.slug = CAST(:areaSlug AS text))
			  AND (CAST(:setting AS text) IS NULL OR f.setting IN (CAST(:setting AS text), 'BOTH'))
			  AND EXISTS (SELECT 1 FROM fair_dates w
			              WHERE w.fair_id = f.id
			                AND w.ends_at > CAST(:windowFrom AS timestamp)
			                AND w.starts_at < CAST(:windowTo AS timestamp))
			GROUP BY f.id, c.slug, c.name, fc.name, fc.slug, a.name, a.slug, img.thumbnail_url, clock.now_local
			ORDER BY (CASE WHEN bool_or(fd.starts_at <= clock.now_local) THEN 0 ELSE 1 END),
			         nextStartsAt, f.id
			""")
	List<FairCardRow> findLiveAndUpcomingCards(@Param("citySlug") String citySlug,
			@Param("categorySlug") String categorySlug,
			@Param("areaSlug") String areaSlug,
			@Param("setting") String setting,
			@Param("windowFrom") LocalDateTime windowFrom,
			@Param("windowTo") LocalDateTime windowTo);

	/** Per active city: how many published fairs are on now or still have a date ahead (cities with none are left out). */
	@Query(nativeQuery = true, value = """
			WITH clock AS (SELECT (now() AT TIME ZONE 'Asia/Kolkata')::timestamp AS now_local)
			SELECT c.slug AS citySlug, COUNT(DISTINCT f.id) AS fairCount
			FROM fairs f
			CROSS JOIN clock
			JOIN cities c      ON c.id = f.city_id
			JOIN fair_dates fd ON fd.fair_id = f.id AND fd.ends_at > clock.now_local
			WHERE c.is_active AND f.status = 'PUBLISHED'
			GROUP BY c.slug
			""")
	List<CityFairCount> countUpcomingByCity();

	/** Loads a fair with everything the details page shows about it, in one query. */
	@EntityGraph(attributePaths = { "category", "city", "area", "venue", "venue.area" })
	Optional<Fair> findByIdAndStatusNot(Long id, FairStatus status);

	/** Same as above for any status (admin view, includes drafts). */
	@EntityGraph(attributePaths = { "category", "city", "area", "venue", "venue.area" })
	Optional<Fair> findWithDetailsById(Long id);
}
