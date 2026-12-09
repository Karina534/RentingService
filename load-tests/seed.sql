-- Local fixture credentials:
--   dz10-owner@example.test / Dz10OwnerLocal!
--   dz10-guest@example.test / Dz10GuestLocal!

\set ON_ERROR_STOP on
\if :{?owner_password_hash}
\else
\set owner_password_hash '$2a$10$/Y9Zx4wqOhFlBqdZ95NesOalWnvHK9KA1dItMdVazFm4ndz9GWI4O'
\endif
\if :{?guest_password_hash}
\else
\set guest_password_hash '$2a$10$mo/2YWYZyCdzCZ52DkD6Vuc.84921rjj4Vl6CjHno5DqA5q3cWMdW'
\endif

BEGIN;

DO $$
BEGIN
    PERFORM pg_advisory_xact_lock(hashtext('rentingservice-load-tests-dz10'));
END;
$$;

WITH inserted AS (
    INSERT INTO users (username, email, password_hash, phone, verified)
    VALUES
        ('DZ10 Owner', 'dz10-owner@example.test', :'owner_password_hash', '+79990001001', FALSE),
        ('DZ10 Guest', 'dz10-guest@example.test', :'guest_password_hash', '+79990001002', FALSE)
    ON CONFLICT (email) DO NOTHING
    RETURNING id
)
SELECT count(*) AS users_created FROM inserted
\gset

SELECT
    (SELECT id FROM users WHERE email = 'dz10-owner@example.test') AS owner_id,
    (SELECT id FROM users WHERE email = 'dz10-guest@example.test') AS guest_id
\gset

CREATE TEMP TABLE dz10_catalog ON COMMIT DROP AS
SELECT
    number,
    '[k6-dz10] Listing ' || lpad(number::text, 4, '0') AS title,
    CASE WHEN number <= 900 THEN 'DAILY' ELSE 'MONTHLY' END AS rent_mode,
    number <= 800 OR number > 900 AS is_active,
    (ARRAY['STUDIO', 'ONE_ROOM', 'TWO_ROOM'])[(number - 1) % 3 + 1] AS house_type,
    NULL::bigint AS listing_id
FROM generate_series(1, 1000) AS series(number);

WITH inserted AS (
    INSERT INTO listings (owner_id, rent_mode, title, description, address, house_type, is_active)
    SELECT
        :owner_id, fixture.rent_mode, fixture.title, 'Synthetic load-test listing',
        'Test Street ' || fixture.number, fixture.house_type, fixture.is_active
    FROM dz10_catalog AS fixture
    WHERE NOT EXISTS (
        SELECT 1
        FROM listings AS existing
        WHERE existing.owner_id = :owner_id AND existing.title = fixture.title
    )
    RETURNING rent_mode, is_active
)
SELECT
    count(*) FILTER (WHERE rent_mode = 'DAILY' AND is_active) AS active_daily_created,
    count(*) FILTER (WHERE rent_mode = 'DAILY' AND NOT is_active) AS inactive_daily_created,
    count(*) FILTER (WHERE rent_mode = 'MONTHLY' AND is_active) AS active_monthly_created
FROM inserted
\gset

UPDATE dz10_catalog AS fixture
SET listing_id = listing.id
FROM listings AS listing
WHERE listing.owner_id = :owner_id AND listing.title = fixture.title;

INSERT INTO listing_daily (listing_id, price_per_night)
SELECT fixture.listing_id, 2000 + (fixture.number % 80) * 50
FROM dz10_catalog AS fixture
WHERE fixture.rent_mode = 'DAILY'
ON CONFLICT (listing_id) DO NOTHING;

INSERT INTO listing_monthly (listing_id, price_per_month)
SELECT fixture.listing_id, 25000 + (fixture.number % 40) * 1000
FROM dz10_catalog AS fixture
WHERE fixture.rent_mode = 'MONTHLY'
ON CONFLICT (listing_id) DO NOTHING;

WITH inserted AS (
    INSERT INTO bookings (
        listing_id, guest_id, status, start_date, end_date, price_per_night_snapshot, total_amount
    )
    SELECT fixture.listing_id, :guest_id, 'PENDING', CURRENT_DATE + 7, CURRENT_DATE + 9,
           daily.price_per_night, daily.price_per_night * 2
    FROM dz10_catalog AS fixture
    JOIN listing_daily AS daily ON daily.listing_id = fixture.listing_id
    WHERE fixture.number <= 5
      AND NOT EXISTS (
          SELECT 1
          FROM bookings AS existing
          WHERE existing.guest_id = :guest_id AND existing.listing_id = fixture.listing_id
      )
    RETURNING id
)
SELECT count(*) AS bookings_created FROM inserted
\gset

WITH inserted AS (
    INSERT INTO chats (user1_id, user2_id, listing_id)
    SELECT LEAST(:owner_id, :guest_id), GREATEST(:owner_id, :guest_id), listing_id
    FROM dz10_catalog
    WHERE number = 1
    ON CONFLICT (user1_id, user2_id, listing_id) DO NOTHING
    RETURNING id
)
SELECT count(*) AS chats_created FROM inserted
\gset

SELECT
    (SELECT chat.id
       FROM chats AS chat
       JOIN dz10_catalog AS fixture ON fixture.listing_id = chat.listing_id
      WHERE fixture.number = 1
        AND chat.user1_id = LEAST(:owner_id, :guest_id)
        AND chat.user2_id = GREATEST(:owner_id, :guest_id)) AS seed_chat_id,
    (SELECT min(booking.id)
       FROM bookings AS booking
       JOIN dz10_catalog AS fixture ON fixture.listing_id = booking.listing_id
      WHERE fixture.number = 1 AND booking.guest_id = :guest_id) AS seed_booking_id
\gset

COMMIT;

\echo USERS_CREATED=:users_created
\echo ACTIVE_DAILY_CREATED=:active_daily_created
\echo INACTIVE_DAILY_CREATED=:inactive_daily_created
\echo ACTIVE_MONTHLY_CREATED=:active_monthly_created
\echo BOOKINGS_CREATED=:bookings_created
\echo CHATS_CREATED=:chats_created
\echo CHAT_ID=:seed_chat_id
\echo BOOKING_ID=:seed_booking_id
