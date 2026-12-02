package com.fairapp.dev;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * DEV / QA ONLY: seeds sample fairs per city ONCE, with fixed ids, so links never change:
 * Bengaluru = 1001-1005, Delhi = 1006-1010, Jaipur = 1011-1015.
 * A city whose sample fairs already exist is left untouched, so manual edits are kept; a newly added city
 * is seeded without affecting the others. Active only when app.sample-data.enabled=true, which the "dev" and
 * "qa" profiles set and "prod" never does:
 *   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
 * As a second safety net it refuses to run against a database user listed in
 * app.sample-data.forbidden-db-users (the production database).
 * To wipe and recreate ALL sample fairs with fresh dates (relative to today), start once with:
 *   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments=--app.dev.reset-sample-data=true
 * All sample rows belong to the organiser demo@fairapp.local; real data is never touched.
 * Phone numbers are placeholders (+91 90000 000xx), not real contacts.
 */
@Component
@ConditionalOnBooleanProperty("app.sample-data.enabled")
public class DevSampleData implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DevSampleData.class);
	private static final String DEMO_EMAIL = "demo@fairapp.local";
	private static final long LAST_SAMPLE_FAIR_ID = 1015;
	private static final String[] SAMPLE_VENUES = {
			"Indiranagar Community Grounds", "Jayanagar 4th Block Grounds", "Whitefield Arts Courtyard",
			"HKV Community Courtyard", "Inner Circle Lawns", "Lajpat Nagar Central Market Grounds",
			"Ram Niwas Garden Lawns", "Vaishali Community Grounds", "Amer Road Heritage Grounds" };

	private final JdbcTemplate jdbc;
	private final boolean reset;
	private final String dbUser;
	private final List<String> forbiddenDbUsers;

	public DevSampleData(JdbcTemplate jdbc, @Value("${app.dev.reset-sample-data:false}") boolean reset,
			@Value("${spring.datasource.username:}") String dbUser,
			@Value("${app.sample-data.forbidden-db-users:}") List<String> forbiddenDbUsers) {
		this.jdbc = jdbc;
		this.reset = reset;
		this.dbUser = dbUser;
		this.forbiddenDbUsers = forbiddenDbUsers;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (forbiddenDbUsers.contains(dbUser)) {
			// Never write dummy data into production, even if a QA/dev setting is pointed at it by mistake.
			throw new IllegalStateException("Refusing to load sample data into the production database (user "
					+ dbUser + "). Check the environment flag and DB settings.");
		}
		if (reset) {
			removeAllSampleData();
			log.info("DEV sample data reset requested: recreating all sample fairs");
		}
		LocalDate today = LocalDate.now();
		long org = demoOrganizer();

		seedCity("bengaluru", 1001, () -> seedBengaluru(org, today));
		seedCity("delhi", 1006, () -> seedDelhi(org, today));
		seedCity("jaipur", 1011, () -> seedJaipur(org, today));

		// Fairs created normally later get ids after the fixed sample range, never inside it.
		jdbc.queryForObject("SELECT setval(pg_get_serial_sequence('fairs', 'id'), GREATEST((SELECT MAX(id) FROM fairs), ?))",
				Long.class, LAST_SAMPLE_FAIR_ID);
	}

	private void seedCity(String citySlug, long firstId, Runnable seeder) {
		Integer present = jdbc.queryForObject("SELECT count(*) FROM fairs WHERE id = ?", Integer.class, firstId);
		if (present != null && present > 0) {
			log.info("DEV sample data for {} already present (from id {}); left unchanged", citySlug, firstId);
			return;
		}
		seeder.run();
		log.info("DEV sample data created for {}: fair ids {}-{}", citySlug, firstId, firstId + 4);
	}

	// ---------------------------------------------------------------- Bengaluru: 1001-1005

	private void seedBengaluru(long org, LocalDate today) {
		String city = "bengaluru";

		long indiranagar = venue(city, "indiranagar", "Indiranagar Community Grounds", "100 Feet Road, HAL 2nd Stage",
				"Opposite Indiranagar Metro Station", "560038", "12.978400", "77.640800");
		long flea = fair(1001, org, city, "flea-market", "indiranagar", "Indiranagar Sunday Flea",
				"Pre-loved fashion, vintage finds, vinyl records and street food. Bring your own bag!",
				"EXACT_VENUE", indiranagar, 0);
		date(flea, today.plusDays(3), "16:00", 300);
		date(flea, today.plusDays(10), "16:00", 300);
		stall(flea, "Craft / thrift table", "6x4 ft", 100000, 20, 6, "Table, 2 chairs");
		stall(flea, "Food stall", "10x10 ft", 250000, 8, 2, "Canopy, 1 power point");
		contact(flea, "Ananya (Organiser)", "ORGANIZER", "+919000000001", true, true);
		contact(flea, "Ravi (Setup)", "SETUP_COORDINATOR", "+919000000002", false, false);

		long food = fair(1002, org, city, "food-festival", "koramangala", "Koramangala Night Food Festival",
				"Regional street food from 40+ home chefs, live music and late-night desserts.",
				"AREA_ONLY", null, 10000);
		date(food, today.plusDays(5), "18:00", 360);
		stall(food, "Food stall with power", "10x10 ft", 350000, 15, 4, "Canopy, 2 power points, water access");
		contact(food, "Meera (Organiser)", "ORGANIZER", "+919000000003", true, true);

		long jayanagar = venue(city, "jayanagar", "Jayanagar 4th Block Grounds", "11th Main Road, 4th Block",
				"Behind the shopping complex", "560011", "12.925000", "77.593800");
		long mela = fair(1003, org, city, "handicraft", "jayanagar", "Jayanagar Handloom & Crafts Mela",
				"Handloom sarees, terracotta, Channapatna toys and artisan jewellery from across Karnataka.",
				"EXACT_VENUE", jayanagar, 0);
		date(mela, today.plusDays(12), "11:00", 480);
		date(mela, today.plusDays(13), "11:00", 480);
		date(mela, today.plusDays(14), "11:00", 480);
		stall(mela, "Artisan stall", "8x8 ft", 180000, 30, 11, "Table, 2 chairs, banner space");
		stall(mela, "Premium corner stall", "10x10 ft", 300000, 6, 1, "Table, 3 chairs, power point");
		contact(mela, "Suresh (Organiser)", "ORGANIZER", "+919000000004", true, true);

		long plants = fair(1004, org, city, "plant-market", "hsr-layout", "HSR Plant & Garden Market",
				"Indoor plants, succulents, pots, compost and gardening workshops.",
				"AREA_ONLY", null, 0);
		date(plants, today.plusDays(7), "08:00", 240);
		stall(plants, "Nursery stall", "10x10 ft", 150000, 12, 5, "Canopy");
		contact(plants, "Kavya (Organiser)", "ORGANIZER", "+919000000005", true, true);

		long whitefield = venue(city, "whitefield", "Whitefield Arts Courtyard", "ITPL Main Road",
				"Next to Phoenix Marketcity", "560066", "12.997400", "77.696100");
		long thrift = fair(1005, org, city, "thrift", "whitefield", "Whitefield Thrift Saturday",
				"Curated thrift and upcycled fashion. Swap corner open all day.",
				"EXACT_VENUE", whitefield, 5000);
		date(thrift, today.plusDays(2), "10:00", 360);
		stall(thrift, "Thrift rack spot", "6x6 ft", 80000, 25, 9, "Clothes rack, 1 chair");
		contact(thrift, "Zoya (Organiser)", "ORGANIZER", "+919000000006", true, true);
	}

	// ---------------------------------------------------------------- Delhi: 1006-1010

	private void seedDelhi(long org, LocalDate today) {
		String city = "delhi";

		long hkv = venue(city, "hauz-khas", "HKV Community Courtyard", "Hauz Khas Village Road",
				"Near the Deer Park entrance", "110016", "28.553500", "77.194000");
		long flea = fair(1006, org, city, "flea-market", "hauz-khas", "Hauz Khas Vintage Flea",
				"Vintage clothing, old Bollywood posters, handmade jewellery and indie zines.",
				"EXACT_VENUE", hkv, 0);
		date(flea, today.plusDays(4), "15:00", 300);
		date(flea, today.plusDays(11), "15:00", 300);
		stall(flea, "Vintage rack spot", "6x6 ft", 120000, 24, 7, "Clothes rack, 1 chair");
		stall(flea, "Snack counter", "8x8 ft", 220000, 6, 2, "Table, 1 power point");
		contact(flea, "Aarav (Organiser)", "ORGANIZER", "+919000000011", true, true);

		long food = fair(1007, org, city, "food-festival", "chandni-chowk", "Old Delhi Winter Food Festival",
				"Parathas, chaat, nihari, daulat ki chaat and kulhad chai from Old Delhi favourites.",
				"AREA_ONLY", null, 15000);
		date(food, today.plusDays(6), "17:00", 300);
		stall(food, "Food stall with power", "10x10 ft", 400000, 20, 6, "Canopy, 2 power points, water access");
		contact(food, "Farhan (Organiser)", "ORGANIZER", "+919000000012", true, true);
		contact(food, "Pooja (On-site)", "ON_SITE_MANAGER", "+919000000013", true, false);

		long cp = venue(city, "connaught-place", "Inner Circle Lawns", "Block A, Inner Circle, Connaught Place",
				"Near Rajiv Chowk Metro, Gate 7", "110001", "28.631500", "77.216700");
		long mela = fair(1008, org, city, "handicraft", "connaught-place", "Connaught Place Handloom Mela",
				"Weavers and artisans from across India: Banarasi silk, Pashmina, Madhubani art and brassware.",
				"EXACT_VENUE", cp, 0);
		date(mela, today.plusDays(9), "11:00", 540);
		date(mela, today.plusDays(10), "11:00", 540);
		date(mela, today.plusDays(11), "11:00", 540);
		stall(mela, "Artisan stall", "8x8 ft", 250000, 40, 14, "Table, 2 chairs, banner space");
		stall(mela, "Corner stall", "10x10 ft", 400000, 8, 2, "Table, 3 chairs, power point");
		contact(mela, "Neha (Organiser)", "ORGANIZER", "+919000000014", true, true);

		long plants = fair(1009, org, city, "plant-market", "saket", "Saket Weekend Plant Market",
				"Winter flowering plants, herbs, bonsai and terracotta planters.",
				"AREA_ONLY", null, 0);
		date(plants, today.plusDays(8), "08:00", 240);
		stall(plants, "Nursery stall", "10x10 ft", 180000, 15, 6, "Canopy");
		contact(plants, "Ishita (Organiser)", "ORGANIZER", "+919000000015", true, true);

		long lajpat = venue(city, "lajpat-nagar", "Lajpat Nagar Central Market Grounds", "Central Market, Lajpat Nagar II",
				"Opposite Lajpat Nagar Metro Station", "110024", "28.567700", "77.243300");
		long festive = fair(1010, org, city, "festive-mela", "lajpat-nagar", "Lajpat Nagar Festive Mela",
				"Festive decor, diyas, gifting hampers, ethnic wear and a live dhol stage.",
				"EXACT_VENUE", lajpat, 0);
		date(festive, today.plusDays(2), "12:00", 480);
		stall(festive, "Festive stall", "8x8 ft", 200000, 30, 4, "Table, 2 chairs, fairy lights");
		contact(festive, "Kabir (Organiser)", "ORGANIZER", "+919000000016", true, true);
	}

	// ---------------------------------------------------------------- Jaipur, the Pink City: 1011-1015

	private void seedJaipur(long org, LocalDate today) {
		String city = "jaipur";

		long ramNiwas = venue(city, "old-city", "Ram Niwas Garden Lawns", "Ram Niwas Garden, Jawaharlal Nehru Marg",
				"Opposite Albert Hall Museum", "302004", "26.911600", "75.819500");
		long textile = fair(1011, org, city, "handicraft", "old-city", "Pink City Block-Print & Mojari Mela",
				"Sanganeri and Bagru block prints, bandhani dupattas, mojaris and blue pottery from Jaipur's artisans.",
				"EXACT_VENUE", ramNiwas, 0);
		date(textile, today.plusDays(5), "11:00", 540);
		date(textile, today.plusDays(6), "11:00", 540);
		date(textile, today.plusDays(7), "11:00", 540);
		stall(textile, "Artisan stall", "8x8 ft", 150000, 35, 12, "Table, 2 chairs, banner space");
		stall(textile, "Corner stall", "10x10 ft", 280000, 8, 3, "Table, 3 chairs, power point");
		contact(textile, "Rekha (Organiser)", "ORGANIZER", "+919000000021", true, true);
		contact(textile, "Manoj (Setup)", "SETUP_COORDINATOR", "+919000000022", false, false);

		long food = fair(1012, org, city, "food-festival", "c-scheme", "Jaipur Sunday Food Festival",
				"Dal baati churma, pyaaz kachori, ghewar and mawa kachori from the city's favourite kitchens.",
				"AREA_ONLY", null, 10000);
		date(food, today.plusDays(3), "17:00", 300);
		stall(food, "Food stall with power", "10x10 ft", 300000, 18, 5, "Canopy, 2 power points, water access");
		contact(food, "Vikram (Organiser)", "ORGANIZER", "+919000000023", true, true);

		long vaishali = venue(city, "vaishali-nagar", "Vaishali Community Grounds", "Amrapali Marg, Vaishali Nagar",
				"Near Amrapali Circle", "302021", "26.912400", "75.743000");
		long flea = fair(1013, org, city, "flea-market", "vaishali-nagar", "Vaishali Nagar Weekend Flea",
				"Thrifted fashion, silver jewellery, vintage brass and handmade candles.",
				"EXACT_VENUE", vaishali, 0);
		date(flea, today.plusDays(4), "16:00", 300);
		date(flea, today.plusDays(11), "16:00", 300);
		stall(flea, "Flea table", "6x4 ft", 90000, 25, 8, "Table, 2 chairs");
		contact(flea, "Sana (Organiser)", "ORGANIZER", "+919000000024", true, true);

		long art = fair(1014, org, city, "art-design", "jawahar-nagar", "Pink City Art & Design Bazaar",
				"Miniature paintings, pichwai art, indie illustrators and live block-printing demos.",
				"AREA_ONLY", null, 0);
		date(art, today.plusDays(9), "10:00", 420);
		stall(art, "Artist wall + table", "8x6 ft", 120000, 20, 7, "Display wall, table, 1 chair");
		contact(art, "Devika (Organiser)", "ORGANIZER", "+919000000025", true, true);

		long amer = venue(city, "amer", "Amer Road Heritage Grounds", "Amer Road",
				"Near the Jal Mahal viewpoint", "302002", "26.953500", "75.846600");
		long night = fair(1015, org, city, "night-market", "amer", "Amer Road Night Market",
				"Lantern-lit bazaar with Rajasthani folk music, kathputli shows and late-night street food.",
				"EXACT_VENUE", amer, 5000);
		date(night, today.plusDays(2), "18:00", 300);
		stall(night, "Night market stall", "8x8 ft", 200000, 30, 6, "Canopy, 1 power point, lantern");
		contact(night, "Arjun (Organiser)", "ORGANIZER", "+919000000026", true, true);
	}

	// ---------------------------------------------------------------- helpers

	private long demoOrganizer() {
		Long existing = jdbc.query("SELECT id FROM organizers WHERE email = ?", rs -> rs.next() ? rs.getLong(1) : null,
				DEMO_EMAIL);
		if (existing != null) {
			return existing;
		}
		return id("""
				INSERT INTO organizers (name, org_name, email, phone, password_hash, instagram)
				VALUES ('Demo Organiser', 'Pop-up Collective', ?, '+919000000001', 'not-a-real-hash', 'demo.popups')
				RETURNING id""", DEMO_EMAIL);
	}

	private void removeAllSampleData() {
		// fair_dates, stall_types, fair_contacts and fair_images are removed by ON DELETE CASCADE
		jdbc.update("DELETE FROM fairs WHERE organizer_id IN (SELECT id FROM organizers WHERE email = ?)", DEMO_EMAIL);
		for (String venue : SAMPLE_VENUES) {
			jdbc.update("DELETE FROM venues WHERE name = ? AND id NOT IN (SELECT venue_id FROM fairs WHERE venue_id IS NOT NULL)",
					venue);
		}
		jdbc.update("DELETE FROM organizers WHERE email = ?", DEMO_EMAIL);
	}

	private long venue(String citySlug, String areaSlug, String name, String address, String landmark, String pincode,
			String lat, String lng) {
		return id("""
				INSERT INTO venues (area_id, name, address_line, landmark, pincode, latitude, longitude)
				VALUES (%s, ?, ?, ?, ?, ?::numeric, ?::numeric) RETURNING id""".formatted(AREA_IN_CITY),
				areaSlug, citySlug, name, address, landmark, pincode, lat, lng);
	}

	private long fair(long fairId, long org, String citySlug, String categorySlug, String areaSlug, String title,
			String description, String locationType, Long venueId, int entryFeePaise) {
		return id("""
				INSERT INTO fairs (id, organizer_id, city_id, area_id, fair_category_id, title, description,
				                   location_type, venue_id, entry_fee_paise, status)
				VALUES (?, ?, (SELECT id FROM cities WHERE slug = ?), %s,
				        (SELECT id FROM fair_categories WHERE slug = ?),
				        ?, ?, ?, ?, ?, 'PUBLISHED') RETURNING id""".formatted(AREA_IN_CITY),
				fairId, org, citySlug, areaSlug, citySlug, categorySlug, title, description, locationType, venueId,
				entryFeePaise);
	}

	/** Looks up an area by slug within one city (two cities may share an area name). Params: areaSlug, citySlug. */
	private static final String AREA_IN_CITY =
			"(SELECT a.id FROM areas a JOIN cities c ON c.id = a.city_id WHERE a.slug = ? AND c.slug = ?)";

	private void date(long fairId, LocalDate date, String start, int minutes) {
		jdbc.update("INSERT INTO fair_dates (fair_id, event_date, start_time, duration_minutes) VALUES (?, ?, ?::time, ?)",
				fairId, date, start, minutes);
	}

	private void stall(long fairId, String name, String size, int pricePaise, int total, int available,
			String includes) {
		jdbc.update("""
				INSERT INTO stall_types (fair_id, name, size, price_paise, total_stalls, stalls_available, includes)
				VALUES (?, ?, ?, ?, ?, ?, ?)""", fairId, name, size, pricePaise, total, available, includes);
	}

	private void contact(long fairId, String name, String role, String phone, boolean whatsapp, boolean primary) {
		jdbc.update("""
				INSERT INTO fair_contacts (fair_id, contact_name, role, phone, is_whatsapp, is_primary)
				VALUES (?, ?, ?, ?, ?, ?)""", fairId, name, role, phone, whatsapp, primary);
	}

	private long id(String sql, Object... args) {
		return jdbc.queryForObject(sql, Long.class, args);
	}
}
