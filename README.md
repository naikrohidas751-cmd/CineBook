# CineBook

![CineBook homepage](./cinebook-homepage.png)

CineBook is a responsive cinema booking demo built with Java 21 and Spring Boot, with an HTML/CSS/JavaScript browser frontend, MySQL, and a separate Java Spring Boot RabbitMQ booking-event worker. The site supports movie discovery, showtimes, interactive seats, customer accounts, demo checkout, booking history and an administrator dashboard. The repository contains no Python source code.

**Live demo:** [cinebook-pggp.onrender.com](https://cinebook-pggp.onrender.com) · **Source:** [GitHub](https://github.com/naikrohidas751-cmd/CineBook)

## Project screenshots

| Movie details and offers | Cinema showtimes |
| --- | --- |
| ![Movie details and preview offers](./screenshots/movie-details-showtimes.png) | ![Cinema showtimes by venue and format](./screenshots/cinema-showtimes.png) |

| Interactive seat selection | Admin booking dashboard |
| --- | --- |
| ![Seat map with selected seats and live total](./screenshots/seat-selection.png) | ![Admin booking and payment dashboard](./screenshots/admin-dashboard.png) |

All listings, showtimes, seats and payment states shown are demo data; the application does not issue real cinema tickets or process payments.

## What works

- Customer registration and sign-in with PBKDF2 password hashing, Spring Security and expiring JWT bearer tokens.
- Movie browsing, search, filters, daily TMDB feed refresh, movie details and ratings.
- City-aware preview theatres and showtimes. Administrators can create managed movies, theatres, screens and shows.
- Server-priced Normal, Silver and Comfort seats. Authenticated users can hold up to 10 seats for 8 minutes. Holds expire automatically and MySQL's unique seat key prevents duplicate confirmed bookings.
- Demo offer codes, snacks, checkout totals and a counter-payment choice. Payment state is stored for reporting; this app does not charge money or issue cinema tickets.
- Account booking history and cancellation before the show starts. Demo bookings are not refundable.
- Role-protected admin pages and APIs for booking records, payment states and catalogue management.
- RabbitMQ `booking.created` events consumed by the Java worker when the Docker stack is running.

## Run with Docker Compose

Requirements: Docker Desktop with Compose. Copy `.env.example` to `.env`, replace the example database and RabbitMQ credentials, and set `CINEBOOK_JWT_SECRET` in `.env` to a private Base64-encoded random key of at least 32 bytes before starting the stack. Generate a key in PowerShell and copy its output into `.env`:

```powershell
Copy-Item .env.example .env
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
docker compose up --build
```

Open `http://localhost:8080`. The administrator page is `http://localhost:8080/admin.html`. RabbitMQ management is at `http://localhost:15672`; the worker health endpoint is `http://localhost:3001/actuator/health`.

To enable an administrator account, set `CINEBOOK_ADMIN_EMAIL` in `.env` to the email address the account will use, register that account on CineBook, and restart the API container:

```powershell
docker compose restart api
```

The application promotes that registered account to the `ADMIN` role on startup. Other new accounts get the `CUSTOMER` role. Admin endpoints check the server-side role; hiding controls in the page does not grant access.

The GitHub Actions workflow runs the Maven verification suite on pushes and pull requests. Run the same check locally with:

```powershell
mvn --batch-mode --no-transfer-progress verify
```

## Local preview without Docker

Requirements: Java 21 and Maven. The local profile uses the H2 file database in `database/` and does not publish RabbitMQ events. The app requires `CINEBOOK_JWT_SECRET` in every runtime profile; generate and set a private key in PowerShell before starting it:

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:CINEBOOK_JWT_SECRET = [Convert]::ToBase64String($bytes)
mvn "-Dspring-boot.run.profiles=local" spring-boot:run
```

Never reuse a test key or commit a real signing key. Open `http://localhost:8080`. Register the account you want to use for administration, set `CINEBOOK_ADMIN_EMAIL` in the IDE or Maven run environment to that account's email, then restart Spring Boot. The local account data and bookings are stored in H2 under `database/`; that directory is excluded from Git.

## Deploy a free demo on Render

The root `render.yaml` configures a free Render web service using the Java 21 Docker image and the local H2 profile. To deploy, sign in to Render, choose **New → Blueprint**, connect the public `CineBook` GitHub repository, and apply the blueprint. Render will build the app and provide an `onrender.com` URL.

This is a demo deployment, not production hosting. Render's free web service sleeps when idle and has an ephemeral filesystem, so accounts and bookings stored in H2 can be lost when the service sleeps, restarts, or redeploys. The app does not process real payments or issue real tickets. Do not enter real personal or payment information.

## Booking and payment limits

Showtimes and seat inventory are preview data unless an administrator enters licensed theatre inventory. A successful preview booking reserves seats in the CineBook database, but it is not a cinema ticket. UPI, card and counter choices create demo payment states only; there is no payment gateway, card collection, charge, refund or cinema confirmation. Connect a licensed cinema inventory provider and a payment provider's test environment before advertising real ticket sales. Never store card numbers or payment credentials in CineBook.

Use fictional contact details while developing. Booking contact fields are stored in the database and visible to authorized administrators. Public confirmation-code lookup returns a reduced booking summary; `/api/bookings/my` returns only bookings linked to the signed-in account.

## API overview

All routes are served from the Spring Boot application.

| Area | Endpoints |
| --- | --- |
| Account | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout` |
| Movies | `GET /api/movies?city=Bengaluru`, `GET /api/movies/{movieId}`, `GET /api/catalog/status` |
| Theatres | `GET /api/theatres?city=Bengaluru`, `GET /api/theatres/{theatreId}`, `GET /api/theatres/{theatreId}/screens` |
| Shows and seats | `GET /api/shows?movieId=...&city=...&date=YYYY-MM-DD`, `GET /api/shows/{showtimeId}/seats` |
| Booking | `POST /api/bookings/hold`, `POST /api/bookings/confirm`, `GET /api/bookings/my`, `POST /api/bookings/{code}/cancel`, `GET /api/bookings/{code}` |
| Offers | `GET /api/offers/{code}?subtotal=...` |
| Admin bookings | `GET /api/admin/bookings`, `GET /api/admin/payments` |
| Admin catalogue | `GET/POST /api/admin/movies`, `PUT/DELETE /api/admin/movies/{id}`; corresponding `/theatres`, `/screens` and `/shows` routes |

Customer and admin routes require `Authorization: Bearer <JWT>`. Register and login requests return a signed JWT. Logging out revokes the token immediately. Admin accounts must have role `ADMIN`; the configured `CINEBOOK_ADMIN_EMAIL` bootstrap promotes only an account with that email. Catalogue records are stored in MySQL/H2 and managed shows appear in the customer showtime list for their city and date.

Interactive API documentation is available at `/swagger-ui.html`; the OpenAPI definition is at `/v3/api-docs`. Authenticate in Swagger UI with a JWT using the **Authorize** button.
Invalid request payloads return a JSON error with `status`, `error`, `message`, `path` and a `fieldErrors` map.

For a seat hold, send `{ "showtimeId": "...", "seats": ["D4", "D5"] }` to `/api/bookings/hold`. The response contains a short-lived `holdToken`. Include that token with the booking details at `/api/bookings/confirm`. Do not trust client-side seat totals: the server reads seat categories and prices from its own inventory rules.

## Movie catalogue updates

Set `TMDB_API_KEY` in the server environment to refresh current India movie listings and ratings from TMDB. CineBook refreshes stale listings at most once every 24 hours and also runs a scheduled refresh at 5:20 AM India time. Without a token, the bundled catalogue and administrator-managed records remain available. TMDB ratings are identified as TMDB ratings; they are not BookMyShow ratings.

This product uses the TMDB API but is not endorsed or certified by TMDB. See [TMDB authentication](https://developer.themoviedb.org/docs/authentication-application), [image sizes](https://developer.themoviedb.org/docs/image-basics), and [TMDB attribution and usage notes](https://developer.themoviedb.org/docs/faq).

## Stop the stack

```powershell
docker compose down
```

MySQL and RabbitMQ data volumes are retained. `docker compose down -v` deletes those volumes and their local development data.
