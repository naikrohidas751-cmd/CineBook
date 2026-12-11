# CineBook

CineBook is a responsive movie discovery and booking-flow app built with Spring Boot. Its layout and flow follow familiar cinema ticketing patterns: choose a city, find a movie, select a date and cinema, pick seats, review the total, and save a booking.

## Run the backend demo

The backend now uses Java 17 / Spring Boot for the REST API, MySQL for bookings and seat reservations, RabbitMQ for booking-created events, and a Node.js worker that consumes those events. The easiest local run requires Docker Desktop with Compose:

```powershell
Copy-Item .env.example .env
docker compose up --build
```

Open `http://localhost:8080`. RabbitMQ management is at `http://localhost:15672` and the Node worker health endpoint is `http://localhost:3001/health`. The example environment credentials are for local development only. Change them before sharing or deploying the stack. Do not commit `.env`.

If Docker is unavailable but Java and Maven are installed, launch the local preview backend with `mvn spring-boot:run -Dspring-boot.run.profiles=local`. This profile uses the existing H2 file at `database/cinebook` so the admin page can be used locally; booking events are not sent to RabbitMQ in this profile. The local default admin key is `change_me_admin_local` unless `CINEBOOK_ADMIN_KEY` is set in the IDE/Maven process environment.

Open `http://localhost:8080/admin.html` for the ticket dashboard. Set `CINEBOOK_ADMIN_KEY` in `.env`, start the stack, then enter that key in the dashboard. When launching Spring from an IDE or Maven outside Compose, set `CINEBOOK_ADMIN_KEY`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, and `RABBITMQ_PASSWORD` in that run configuration; Spring does not read `.env` automatically. The protected `GET /api/admin/bookings` endpoint returns all booking, seat, snack, payment-choice, customer, and contact details. Public booking lookup omits customer contact information. The dashboard can search bookings and export the filtered rows to CSV. If the dashboard says it cannot reach the API, start the Java backend and its MySQL database first.

To stop the stack, run `docker compose down`. Its MySQL and RabbitMQ data volumes are retained. `docker compose down -v` removes those volumes and deletes the local demo data.

The old H2 file database is not automatically copied into MySQL. New bookings are stored in MySQL.

The default city is Bengaluru. The city picker has popular metros, a searchable India-wide list of cities and towns, and a custom-location option when a place is missing. The list follows the popular-cities and searchable-region pattern on [BookMyShow's region selector](https://in.bookmyshow.com/regions).

## Booking flow and API

- `GET /api/cities` - curated city and town suggestions
- `GET /api/movies?city=Bengaluru` - movie catalogue and details
- `GET /api/shows?movieId=avengers-doomsday&city=Bengaluru&date=2026-12-10` - sample cinema showtimes for a date in the next seven days
- `GET /api/shows/{showtimeId}/seats` - sample seat map, tiers, prices, and availability
- `POST /api/bookings` - create a sample booking and reserve its seats
- `GET /api/bookings/{confirmationCode}` - retrieve a saved booking

Bookings and reserved seats persist in MySQL; contact details entered during a preview booking are stored there too, so use fictional sample details. Once a booking transaction commits, Java publishes a `booking.created` event to the durable `cinebook.booking.created` RabbitMQ queue. The Node.js worker consumes and acknowledges those events, and logs a short booking summary without customer contact details. Movie listings are based on titles publicly listed on BookMyShow's Bengaluru movies page. Cinema showtimes, seat inventory, and prices in this project are sample data; they are not supplied by cinemas and do not represent actual ticket availability. Cities outside the metro sample use clearly labeled preview cinema names. The site labels these limitations in the UI.

## Daily movie catalogue and ratings

For current posters, backdrops, release listings, ratings, cast, and crew, configure a TMDB API Read Access Token as the server environment variable `TMDB_API_KEY`. On Windows PowerShell, set it in the terminal before starting Spring Boot:

```powershell
$env:TMDB_API_KEY = "YOUR_TMDB_READ_ACCESS_TOKEN"
mvn spring-boot:run
```

Keep the token private and out of source control. With a token configured, CineBook refreshes India now-playing, upcoming, and trending lists when the catalogue is stale (at most once per 24 hours), and performs a scheduled refresh at 5:20 AM India time. Poster and backdrop images use TMDB's `w500` and `w1280` image sizes. Ratings shown for refreshed titles are TMDB ratings; they are not BookMyShow audience ratings. Without the token, the bundled catalogue remains available and the movie cards may use title artwork fallbacks.



The checkout preview supports sample snack add-ons (popcorn, drinks and a combo) with totals saved to each sample booking. UPI, card and counter options only simulate a payment choice; no payment details are collected and no charge is made. Audience ratings and short reviews are stored locally in the current browser.

This product uses the TMDB API but is not endorsed or certified by TMDB. See [TMDB authentication](https://developer.themoviedb.org/docs/authentication-application), [image sizes](https://developer.themoviedb.org/docs/image-basics), and [TMDB attribution and usage notes](https://developer.themoviedb.org/docs/faq).

Preview checkout supports `CINEBOOK10` (10% off tickets, up to INR 100) and `CINEGIFT200` (INR 200 off ticket totals of INR 1,000 or more). These are demonstration codes; they do not represent a real offer or payment.

## What is needed for live ticket sales

This project does not charge customers or issue cinema tickets. To take real bookings, connect a licensed cinema/aggregator inventory feed for current cinemas, showtimes, prices, and seat holds, then integrate a payment provider and its server-side payment confirmation/webhook flow. The live booking should only be confirmed after the cinema inventory hold and payment are both verified. Do not collect or store card numbers in this app.

