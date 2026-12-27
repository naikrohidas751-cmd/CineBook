CREATE TABLE IF NOT EXISTS bookings (
    confirmation_code VARCHAR(8) PRIMARY KEY,
    movie_id VARCHAR(80) NOT NULL,
    movie_title VARCHAR(180) NOT NULL,
    city VARCHAR(80) NOT NULL,
    cinema VARCHAR(220) NOT NULL,
    show_date DATE NOT NULL,
    show_time VARCHAR(20) NOT NULL,
    show_format VARCHAR(80) NOT NULL,
    seats VARCHAR(120) NOT NULL,
    customer_name VARCHAR(80) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(24) NOT NULL,
    ticket_total DECIMAL(10,2) NOT NULL,
    convenience_fee DECIMAL(10,2) NOT NULL,
    tax DECIMAL(10,2) NOT NULL,
    total DECIMAL(10,2) NOT NULL,
    booked_at TIMESTAMP WITH TIME ZONE NOT NULL
);

ALTER TABLE bookings ADD COLUMN IF NOT EXISTS food_items VARCHAR(500) DEFAULT '' NOT NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS food_total DECIMAL(10,2) DEFAULT 0 NOT NULL;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payment_method VARCHAR(32) DEFAULT 'demo-upi' NOT NULL;

CREATE TABLE IF NOT EXISTS reserved_seats (
    showtime_id VARCHAR(180) NOT NULL,
    seat_id VARCHAR(8) NOT NULL,
    confirmation_code VARCHAR(8) NOT NULL,
    PRIMARY KEY (showtime_id, seat_id),
    FOREIGN KEY (confirmation_code) REFERENCES bookings(confirmation_code)
);

CREATE TABLE IF NOT EXISTS account_users (
    id VARCHAR(36) PRIMARY KEY,
    full_name VARCHAR(80) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(160) NOT NULL,
    role VARCHAR(16) NOT NULL DEFAULT 'CUSTOMER',
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS auth_sessions (
    token_hash CHAR(64) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,
    FOREIGN KEY (user_id) REFERENCES account_users(id)
);

CREATE TABLE IF NOT EXISTS user_bookings (
    user_id VARCHAR(36) NOT NULL,
    confirmation_code VARCHAR(8) NOT NULL,
    PRIMARY KEY (user_id, confirmation_code),
    FOREIGN KEY (user_id) REFERENCES account_users(id),
    FOREIGN KEY (confirmation_code) REFERENCES bookings(confirmation_code)
);

CREATE TABLE IF NOT EXISTS seat_holds (
    showtime_id VARCHAR(180) NOT NULL,
    seat_id VARCHAR(8) NOT NULL,
    hold_token_hash CHAR(64) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    PRIMARY KEY (showtime_id, seat_id),
    FOREIGN KEY (user_id) REFERENCES account_users(id)
);

CREATE TABLE IF NOT EXISTS payment_records (
    payment_id VARCHAR(36) PRIMARY KEY,
    confirmation_code VARCHAR(8) NOT NULL,
    method VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    provider_reference VARCHAR(120),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    FOREIGN KEY (confirmation_code) REFERENCES bookings(confirmation_code)
);

CREATE TABLE IF NOT EXISTS booking_statuses (
    confirmation_code VARCHAR(8) PRIMARY KEY,
    status VARCHAR(32) NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    FOREIGN KEY (confirmation_code) REFERENCES bookings(confirmation_code)
);

CREATE TABLE IF NOT EXISTS catalog_movies (
    id VARCHAR(80) PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    genre VARCHAR(220) NOT NULL,
    runtime_minutes INT NOT NULL DEFAULT 0,
    rating VARCHAR(32) NOT NULL,
    synopsis VARCHAR(2000) NOT NULL,
    poster VARCHAR(1000) NOT NULL DEFAULT '',
    languages_csv VARCHAR(300) NOT NULL,
    format VARCHAR(80) NOT NULL DEFAULT '2D',
    release_label VARCHAR(120) NOT NULL DEFAULT 'Now showing',
    interest VARCHAR(120) NOT NULL DEFAULT 'New listing',
    backdrop VARCHAR(1000) NOT NULL DEFAULT '',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS cinema_theatres (
    id VARCHAR(80) PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    city VARCHAR(80) NOT NULL,
    address VARCHAR(250) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS cinema_screens (
    id VARCHAR(80) PRIMARY KEY,
    theatre_id VARCHAR(80) NOT NULL,
    name VARCHAR(100) NOT NULL,
    seat_count INT NOT NULL,
    formats VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (theatre_id) REFERENCES cinema_theatres(id)
);

CREATE TABLE IF NOT EXISTS cinema_shows (
    id VARCHAR(180) PRIMARY KEY,
    movie_id VARCHAR(80) NOT NULL,
    screen_id VARCHAR(80) NOT NULL,
    show_date DATE NOT NULL,
    show_time VARCHAR(20) NOT NULL,
    format VARCHAR(80) NOT NULL,
    base_price DECIMAL(10,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (movie_id) REFERENCES catalog_movies(id),
    FOREIGN KEY (screen_id) REFERENCES cinema_screens(id)
);
