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
