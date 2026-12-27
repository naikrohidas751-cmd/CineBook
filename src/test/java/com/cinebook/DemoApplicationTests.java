package com.cinebook;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.cinebook.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "CINEBOOK_JWT_SECRET=dGVzdC1jaW5lYm9vay1qd3Qta2V5LWZvci1qdW5pdC10ZXN0cw==")
@ActiveProfiles("local")
class DemoApplicationTests {
	@Autowired
	private BookingService bookingService;

	@Test
	void contextLoads() {
	}

	@Test
	void bundledMoviesUseVerifiedHighResolutionPosters() {
		assertEquals("https://image.tmdb.org/t/p/w780/jzPwsojjFStf5lR5Nm07w2hH56G.jpg",
				bookingService.movie("avengers-doomsday").poster());
		assertEquals("https://image.tmdb.org/t/p/w780/q2oFnkbhYsDKsYMMl8PyGOAPfjY.jpg",
				bookingService.movie("dune-part-three").poster());
		assertEquals("https://image.tmdb.org/t/p/w780/yykeYKbDBM9eUMJUucaaDo2mi1p.jpg",
				bookingService.movie("hexed").poster());
		assertEquals("https://image.tmdb.org/t/p/w780/snFM00mpNAfUzUtkdEW0uDEvXA0.jpg",
				bookingService.movie("wildwood").poster());
		assertEquals("https://image.tmdb.org/t/p/w780/gDiqnP9G9lO3ciafEMVEjvzAXKN.jpg",
				bookingService.movie("ramayana").poster());
	}

}
