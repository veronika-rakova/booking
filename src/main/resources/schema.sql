CREATE TABLE IF NOT EXISTS users (
                                     id BIGINT NOT NULL AUTO_INCREMENT,
                                     user_type VARCHAR(10) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255),
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    phone VARCHAR(50),
    date_of_birth DATE,
    registered_at DATETIME(6),
    last_login_at DATETIME(6),
    status VARCHAR(20),
    is_email_verified BOOLEAN,
    loyalty_points INT,
    company_name VARCHAR(255),
    preferred_payment_method VARCHAR(20),
    admin_level INT,
    department VARCHAR(100),
    PRIMARY KEY (id),
    UNIQUE (email)
    );

CREATE TABLE IF NOT EXISTS rooms (
                                     id BIGINT NOT NULL AUTO_INCREMENT,
                                     name VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    capacity INT NOT NULL,
    floor INT,
    building VARCHAR(255),
    hourly_rate DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    area_sqm DOUBLE,
    has_projector BOOLEAN,
    has_whiteboard BOOLEAN,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE (name)
    );

CREATE TABLE IF NOT EXISTS availability_slots (
                                                  id BIGINT NOT NULL AUTO_INCREMENT,
                                                  room_id BIGINT NOT NULL,
                                                  day_of_week VARCHAR(10) NOT NULL,
    open_time TIME NOT NULL,
    close_time TIME NOT NULL,
    is_active BOOLEAN,
    PRIMARY KEY (id),
    FOREIGN KEY (room_id) REFERENCES rooms (id)
    );

CREATE TABLE IF NOT EXISTS promo_codes (
                                           id BIGINT NOT NULL AUTO_INCREMENT,
                                           code VARCHAR(50) NOT NULL,
    discount_percent INT NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE NOT NULL,
    is_active BOOLEAN,
    PRIMARY KEY (id),
    UNIQUE (code)
    );

CREATE TABLE IF NOT EXISTS bookings (
                                        id BIGINT NOT NULL AUTO_INCREMENT,
                                        client_id BIGINT NOT NULL,
                                        room_id BIGINT NOT NULL,
                                        start_time DATETIME(6) NOT NULL,
    end_time DATETIME(6) NOT NULL,
    total_price DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME(6),
    cancelled_at DATETIME(6),
    cancellation_reason VARCHAR(1000),
    attendees_count INT NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (client_id) REFERENCES users (id),
    FOREIGN KEY (room_id) REFERENCES rooms (id)
    );

CREATE TABLE IF NOT EXISTS payments (
                                        id BIGINT NOT NULL AUTO_INCREMENT,
                                        booking_id BIGINT NOT NULL,
                                        promo_code_id BIGINT,
                                        amount DECIMAL(12, 2) NOT NULL,
    method VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    paid_at DATETIME(6),
    transaction_id VARCHAR(100),
    PRIMARY KEY (id),
    UNIQUE (booking_id),
    FOREIGN KEY (booking_id) REFERENCES bookings (id),
    FOREIGN KEY (promo_code_id) REFERENCES promo_codes (id)
    );

CREATE TABLE IF NOT EXISTS invoices (
                                        id BIGINT NOT NULL AUTO_INCREMENT,
                                        payment_id BIGINT NOT NULL,
                                        number VARCHAR(50) NOT NULL,
    issued_at DATETIME(6),
    due_at DATETIME(6),
    total_amount DECIMAL(12, 2) NOT NULL,
    is_paid BOOLEAN,
    PRIMARY KEY (id),
    UNIQUE (payment_id),
    UNIQUE (number),
    FOREIGN KEY (payment_id) REFERENCES payments (id)
    );

CREATE TABLE IF NOT EXISTS refunds (
                                       id BIGINT NOT NULL AUTO_INCREMENT,
                                       payment_id BIGINT NOT NULL,
                                       amount DECIMAL(12, 2) NOT NULL,
    reason VARCHAR(1000),
    created_at DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE (payment_id),
    FOREIGN KEY (payment_id) REFERENCES payments (id)
    );

CREATE TABLE IF NOT EXISTS reviews (
                                       id BIGINT NOT NULL AUTO_INCREMENT,
                                       booking_id BIGINT NOT NULL,
                                       rating INT NOT NULL,
                                       comment VARCHAR(2000),
    created_at DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE (booking_id),
    FOREIGN KEY (booking_id) REFERENCES bookings (id)
    );

CREATE TABLE IF NOT EXISTS notifications (
                                             id BIGINT NOT NULL AUTO_INCREMENT,
                                             user_id BIGINT NOT NULL,
                                             type VARCHAR(30) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    is_read BOOLEAN,
    created_at DATETIME(6),
    sent_at DATETIME(6),
    PRIMARY KEY (id),
    FOREIGN KEY (user_id) REFERENCES users (id)
    );

CREATE TABLE IF NOT EXISTS history (
                                       id VARCHAR(36) NOT NULL,
    class_name VARCHAR(100) NOT NULL,
    created_date DATETIME(6),
    actor VARCHAR(100),
    method_name VARCHAR(100) NOT NULL,
    object TEXT,
    status VARCHAR(20) NOT NULL,
    PRIMARY KEY (id)
    );