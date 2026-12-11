package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
class DemoApplicationTests {
	@Autowired
	private BookingService bookingService;

	@Test
	void contextLoads() {
	}

	@Test
	void bundledDuneListingOmitsUnavailablePoster() {
		assertTrue(bookingService.movie("dune-part-three").poster().isBlank());
	}

}
