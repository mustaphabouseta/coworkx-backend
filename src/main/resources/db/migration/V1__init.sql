-- Coworkx Database Schema
-- V1__init.sql

-- ============================================
-- Users table
-- ============================================
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- Coworking Spaces table
-- ============================================
CREATE TABLE IF NOT EXISTS coworking_spaces (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    city VARCHAR(100),
    country VARCHAR(100),
    description TEXT,
    amenities TEXT,
    opening_hours VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- Rooms table
-- ============================================
CREATE TABLE IF NOT EXISTS rooms (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    capacity INTEGER,
    price_per_hour DECIMAL(10, 2),
    coworking_space_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rooms_coworking_space
        FOREIGN KEY (coworking_space_id)
        REFERENCES coworking_spaces(id)
        ON DELETE CASCADE
);

-- ============================================
-- Reservations table
-- ============================================
CREATE TABLE IF NOT EXISTS reservations (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    status VARCHAR(50) NOT NULL,
    total_price DECIMAL(10, 2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reservations_room
        FOREIGN KEY (room_id)
        REFERENCES rooms(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_reservations_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_end_time_after_start_time
        CHECK (end_time > start_time)
);

-- ============================================
-- Payments table
-- ============================================
CREATE TABLE IF NOT EXISTS payments (
    id BIGSERIAL PRIMARY KEY,
    amount DECIMAL(10, 2) NOT NULL,
    method VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    reservation_id BIGINT NOT NULL UNIQUE,
    CONSTRAINT fk_payments_reservation
        FOREIGN KEY (reservation_id)
        REFERENCES reservations(id)
        ON DELETE CASCADE
);

-- ============================================
-- Indexes for better query performance
-- ============================================

-- Users indexes
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);

-- Spaces indexes
CREATE INDEX IF NOT EXISTS idx_spaces_city ON coworking_spaces(city);
CREATE INDEX IF NOT EXISTS idx_spaces_country ON coworking_spaces(country);

-- Rooms indexes
CREATE INDEX IF NOT EXISTS idx_rooms_space_id ON rooms(coworking_space_id);
CREATE INDEX IF NOT EXISTS idx_rooms_type ON rooms(type);
CREATE INDEX IF NOT EXISTS idx_rooms_price ON rooms(price_per_hour);
CREATE INDEX IF NOT EXISTS idx_rooms_capacity ON rooms(capacity);

-- Reservations indexes
CREATE INDEX IF NOT EXISTS idx_reservations_room_id ON reservations(room_id);
CREATE INDEX IF NOT EXISTS idx_reservations_user_id ON reservations(user_id);
CREATE INDEX IF NOT EXISTS idx_reservations_status ON reservations(status);
CREATE INDEX IF NOT EXISTS idx_reservations_start_time ON reservations(start_time);
CREATE INDEX IF NOT EXISTS idx_reservations_end_time ON reservations(end_time);
CREATE INDEX IF NOT EXISTS idx_reservations_time_range ON reservations(start_time, end_time);

-- Payments indexes
CREATE INDEX IF NOT EXISTS idx_payments_reservation_id ON payments(reservation_id);
CREATE INDEX IF NOT EXISTS idx_payments_status ON payments(status);
CREATE INDEX IF NOT EXISTS idx_payments_created_at ON payments(created_at);

-- ============================================
-- Default data
-- ============================================

-- Insert default users (passwords are BCrypt encoded)
-- admin@coworkx.com / admin123
-- user@coworkx.com / user123
INSERT INTO users (name, email, password, role) VALUES
                                                    ('Admin', 'admin@coworkx.com', '$2a$12$SvjXPM5QRCLLZH5aQ5cQdOHxfxPkbEVSAh7GVaomu7qxJk2qTSHiW', 'ROLE_ADMIN'),
                                                    ('User',  'user@coworkx.com',  '$2a$12$SvjXPM5QRCLLZH5aQ5cQdOHxfxPkbEVSAh7GVaomu7qxJk2qTSHiW', 'ROLE_USER')
    ON CONFLICT (email) DO NOTHING;

-- ============================================
-- Comments for documentation
-- ============================================

COMMENT ON TABLE users IS 'Users of the coworking platform';
COMMENT ON TABLE coworking_spaces IS 'Physical coworking spaces/locations';
COMMENT ON TABLE rooms IS 'Rooms within coworking spaces (OPEN_SPACE, PRIVATE_OFFICE, MEETING_ROOM)';
COMMENT ON TABLE reservations IS 'Room reservations/bookings';
COMMENT ON TABLE payments IS 'Payment records for reservations';

COMMENT ON COLUMN reservations.status IS 'PENDING_PAYMENT, CONFIRMED, CANCELLED';
COMMENT ON COLUMN payments.status IS 'PENDING, PAID, FAILED';
COMMENT ON COLUMN payments.method IS 'CARD, CASH, TRANSFER';
COMMENT ON COLUMN rooms.type IS 'OPEN_SPACE, PRIVATE_OFFICE, MEETING_ROOM';
COMMENT ON COLUMN users.role IS 'ROLE_USER, ROLE_ADMIN';
