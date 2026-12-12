-- ============================================================================
-- Prostore Database Seed Data V2 (Idempotent - Safe for Local/Test/CI)
-- Dev test password for seeded accounts below: "123456" (BCrypt cost 10)
-- ============================================================================

-- 1. Roles
INSERT INTO roles (code, description)
VALUES
    ('ADMIN', 'System administrator and storefront owner'),
    ('CUSTOMER', 'Authenticated customer able to manage cart and orders')
ON CONFLICT (code) DO NOTHING;

-- 2. Users (admin@prostore.com & user@prostore.com)
INSERT INTO users (role_id, email, password_hash, first_name, last_name, phone)
VALUES
    (
        (SELECT id FROM roles WHERE code = 'ADMIN'),
        'admin@prostore.com',
        '$2a$10$K9S8eiCumQ62iMDIHs/wCuEW.xQY/YF99OpEr9F1WIQr6CABK4cZK',
        'Truong',
        'Admin',
        '0900000001'
    ),
    (
        (SELECT id FROM roles WHERE code = 'CUSTOMER'),
        'user@prostore.com',
        '$2a$10$K9S8eiCumQ62iMDIHs/wCuEW.xQY/YF99OpEr9F1WIQr6CABK4cZK',
        'Minh',
        'Customer',
        '0900000002'
    )
ON CONFLICT (email) DO NOTHING;

-- 3. Categories (4 Showroom Chapters)
INSERT INTO categories (name, slug, description)
VALUES
    ('Menswear & Style', 'menswear-style', 'Tailored shirts, structured jackets, and minimalist menswear staples'),
    ('Tech & Setup', 'tech-setup', 'Desk hardware, studio lighting, and minimalist productivity accessories'),
    ('Audio & Gear', 'audio-gear', 'Headphones, speakers, and portable creator sound equipment'),
    ('Lifestyle & EDC', 'lifestyle-edc', 'Everyday carry gear and travel-ready essentials')
ON CONFLICT (slug) DO NOTHING;

-- 4. Products (10 items: 5 DIRECT + 5 AFFILIATE across 4 categories)
INSERT INTO products (
    category_id, product_type, name, slug, brand, description,
    price, stock_quantity, image_url, images, rating, num_reviews,
    is_featured, merchant, affiliate_url, highlight_tag, active
)
VALUES
    -- DIRECT Products (5)
    (
        (SELECT id FROM categories WHERE slug = 'menswear-style'),
        'DIRECT',
        'Polo Sporting Stretch Shirt',
        'polo-sporting-stretch-shirt',
        'Polo',
        'Classic Polo tailored shirt with breathable four-way stretch cotton for studio and evening wear.',
        59.99, 15, '/images/sample-products/p1-1.jpg',
        '["/images/sample-products/p1-1.jpg","/images/sample-products/p1-2.jpg"]'::jsonb,
        4.80, 128, TRUE, NULL, NULL, 'In-House Drop', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'menswear-style'),
        'DIRECT',
        'Tommy Hilfiger Classic Fit Jacket',
        'tommy-hilfiger-classic-fit-jacket',
        'Tommy Hilfiger',
        'Tailored monochrome layering jacket with subtle weave texture and reinforced cuffs.',
        99.95, 8, '/images/sample-products/p3-1.jpg',
        '["/images/sample-products/p3-1.jpg","/images/sample-products/p3-2.jpg"]'::jsonb,
        4.90, 64, FALSE, NULL, NULL, 'Limited Stock', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'tech-setup'),
        'DIRECT',
        'Keychron Low-Profile Studio Kit',
        'keychron-low-profile-studio-kit',
        'Atelier Tech',
        'Aluminum wireless mechanical desk kit engineered for quiet tactile workflows.',
        129.00, 18, '/images/sample-products/p5-1.jpg',
        '["/images/sample-products/p5-1.jpg","/images/sample-products/p5-2.jpg"]'::jsonb,
        4.90, 215, TRUE, NULL, NULL, 'Creator Setup', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'lifestyle-edc'),
        'DIRECT',
        'Calvin Klein Everyday Slim Essential',
        'calvin-klein-everyday-slim',
        'Calvin Klein',
        'Lightweight wrinkle-resistant daily essential tailored for travel and busy schedules.',
        39.95, 20, '/images/sample-products/p4-1.jpg',
        '["/images/sample-products/p4-1.jpg","/images/sample-products/p4-2.jpg"]'::jsonb,
        4.60, 82, FALSE, NULL, NULL, 'Daily Essential', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'audio-gear'),
        'DIRECT',
        'Studio Monitor Desk Stand',
        'studio-monitor-desk-stand',
        'Soundcraft',
        'CNC-machined matte aluminum acoustic isolation stands for compact studio monitors.',
        64.50, 12, '/images/sample-products/p6-2.jpg',
        '["/images/sample-products/p6-2.jpg","/images/sample-products/p6-1.jpg"]'::jsonb,
        4.70, 41, FALSE, NULL, NULL, 'Studio Grade', TRUE
    ),

    -- AFFILIATE Products (5)
    (
        (SELECT id FROM categories WHERE slug = 'menswear-style'),
        'AFFILIATE',
        'Brooks Brothers Long Sleeve Shirt',
        'brooks-brothers-long-sleeve-shirt',
        'Brooks Brothers',
        'Non-iron woven Oxford with structured collar and clean drape curated for minimalist wardrobes.',
        85.90, 0, '/images/sample-products/p2-1.jpg',
        '["/images/sample-products/p2-1.jpg","/images/sample-products/p2-2.jpg"]'::jsonb,
        4.70, 94, TRUE, 'TikTok Shop', 'https://www.tiktok.com/shop', 'Viral Drop', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'audio-gear'),
        'AFFILIATE',
        'Monolith ANC Studio Headphones',
        'monolith-anc-studio-headphones',
        'Soundcraft',
        'Cinematic soundstage with adaptive noise cancellation and 45-hour battery life.',
        149.50, 0, '/images/sample-products/p6-1.jpg',
        '["/images/sample-products/p6-1.jpg","/images/sample-products/p6-2.jpg"]'::jsonb,
        4.90, 176, TRUE, 'Amazon', 'https://www.amazon.com', 'Editor Choice', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'tech-setup'),
        'AFFILIATE',
        'BenQ ScreenBar Halo Light',
        'benq-screenbar-halo-light',
        'Atelier Tech',
        'Asymmetric desk monitor light bar eliminating screen glare with wireless rotary puck.',
        169.00, 0, '/images/sample-products/p5-2.jpg',
        '["/images/sample-products/p5-2.jpg","/images/sample-products/p5-1.jpg"]'::jsonb,
        4.85, 110, TRUE, 'Shopee', 'https://shopee.vn', 'Director Pick', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'lifestyle-edc'),
        'AFFILIATE',
        'Bellroy Transit Workpack 20L',
        'bellroy-transit-workpack-20l',
        'Bellroy',
        'Weather-resistant everyday backpack with dedicated 16-inch laptop compartment and quick-access pockets.',
        189.00, 0, '/images/sample-products/p4-2.jpg',
        '["/images/sample-products/p4-2.jpg","/images/sample-products/p4-1.jpg"]'::jsonb,
        4.80, 67, FALSE, 'Lazada', 'https://www.lazada.vn', 'Travel Pick', TRUE
    ),
    (
        (SELECT id FROM categories WHERE slug = 'menswear-style'),
        'AFFILIATE',
        'Uniqlo U Heavyweight Overshirt',
        'uniqlo-u-heavyweight-overshirt',
        'Uniqlo',
        'Boxy heavyweight cotton twill overshirt designed for clean seasonal layering.',
        49.90, 0, '/images/sample-products/p1-2.jpg',
        '["/images/sample-products/p1-2.jpg","/images/sample-products/p1-1.jpg"]'::jsonb,
        4.65, 143, FALSE, 'Shopee', 'https://shopee.vn', 'Best Value', TRUE
    )
ON CONFLICT (slug) DO NOTHING;

-- 5. Addresses
INSERT INTO addresses (user_id, full_name, street, city, postal_code, country, is_default)
SELECT u.id, 'Minh Customer', '123 Nguyen Hue, District 1', 'Ho Chi Minh City', '700000', 'Vietnam', TRUE
FROM users u
WHERE u.email = 'user@prostore.com'
  AND NOT EXISTS (
      SELECT 1 FROM addresses a WHERE a.user_id = u.id AND a.street = '123 Nguyen Hue, District 1'
  );

INSERT INTO addresses (user_id, full_name, street, city, postal_code, country, is_default)
SELECT u.id, 'Truong Admin', '45 Le Loi, District 1', 'Ho Chi Minh City', '700000', 'Vietnam', TRUE
FROM users u
WHERE u.email = 'admin@prostore.com'
  AND NOT EXISTS (
      SELECT 1 FROM addresses a WHERE a.user_id = u.id AND a.street = '45 Le Loi, District 1'
  );

-- 6. Cart & Cart Items (DIRECT products only) for user@prostore.com
INSERT INTO carts (user_id)
SELECT id FROM users WHERE email = 'user@prostore.com'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO cart_items (cart_id, product_id, quantity)
SELECT c.id, p.id, 1
FROM carts c
JOIN users u ON c.user_id = u.id
JOIN products p ON p.slug = 'polo-sporting-stretch-shirt'
WHERE u.email = 'user@prostore.com'
ON CONFLICT (cart_id, product_id) DO NOTHING;

INSERT INTO cart_items (cart_id, product_id, quantity)
SELECT c.id, p.id, 2
FROM carts c
JOIN users u ON c.user_id = u.id
JOIN products p ON p.slug = 'calvin-klein-everyday-slim'
WHERE u.email = 'user@prostore.com'
ON CONFLICT (cart_id, product_id) DO NOTHING;

-- 7. Sample Orders (1 PENDING + 1 DELIVERED)
INSERT INTO orders (
    user_id, shipping_address_id, payment_method,
    items_price, shipping_price, tax_price, total_price,
    is_paid, paid_at, is_delivered, delivered_at, status
)
SELECT
    u.id, a.id, 'Stripe',
    129.00, 0.00, 19.35, 148.35,
    FALSE, NULL, FALSE, NULL, 'PENDING'
FROM users u
JOIN addresses a ON a.user_id = u.id AND a.is_default = TRUE
WHERE u.email = 'user@prostore.com'
  AND NOT EXISTS (
      SELECT 1 FROM orders o WHERE o.user_id = u.id AND o.status = 'PENDING' AND o.total_price = 148.35
  );

INSERT INTO orders (
    user_id, shipping_address_id, payment_method,
    items_price, shipping_price, tax_price, total_price,
    is_paid, paid_at, is_delivered, delivered_at, status
)
SELECT
    u.id, a.id, 'PayPal',
    99.94, 10.00, 14.99, 124.93,
    TRUE, NOW() - INTERVAL '3 days', TRUE, NOW() - INTERVAL '1 day', 'DELIVERED'
FROM users u
JOIN addresses a ON a.user_id = u.id AND a.is_default = TRUE
WHERE u.email = 'user@prostore.com'
  AND NOT EXISTS (
      SELECT 1 FROM orders o WHERE o.user_id = u.id AND o.status = 'DELIVERED' AND o.total_price = 124.93
  );

-- 8. Order Items
INSERT INTO order_items (order_id, product_id, product_name, image_url, quantity, unit_price, subtotal)
SELECT o.id, p.id, p.name, p.image_url, 1, 129.00, 129.00
FROM orders o
JOIN users u ON o.user_id = u.id
JOIN products p ON p.slug = 'keychron-low-profile-studio-kit'
WHERE u.email = 'user@prostore.com' AND o.status = 'PENDING' AND o.total_price = 148.35
  AND NOT EXISTS (
      SELECT 1 FROM order_items oi WHERE oi.order_id = o.id AND oi.product_id = p.id
  );

INSERT INTO order_items (order_id, product_id, product_name, image_url, quantity, unit_price, subtotal)
SELECT o.id, p.id, p.name, p.image_url, 1, 59.99, 59.99
FROM orders o
JOIN users u ON o.user_id = u.id
JOIN products p ON p.slug = 'polo-sporting-stretch-shirt'
WHERE u.email = 'user@prostore.com' AND o.status = 'DELIVERED' AND o.total_price = 124.93
  AND NOT EXISTS (
      SELECT 1 FROM order_items oi WHERE oi.order_id = o.id AND oi.product_id = p.id
  );

INSERT INTO order_items (order_id, product_id, product_name, image_url, quantity, unit_price, subtotal)
SELECT o.id, p.id, p.name, p.image_url, 1, 39.95, 39.95
FROM orders o
JOIN users u ON o.user_id = u.id
JOIN products p ON p.slug = 'calvin-klein-everyday-slim'
WHERE u.email = 'user@prostore.com' AND o.status = 'DELIVERED' AND o.total_price = 124.93
  AND NOT EXISTS (
      SELECT 1 FROM order_items oi WHERE oi.order_id = o.id AND oi.product_id = p.id
  );

-- 9. Audit Logs Sample
INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, metadata)
SELECT u.id, 'SEED_INIT', 'SYSTEM', 'V2', '{"source":"V2__seed_data.sql"}'::jsonb
FROM users u
WHERE u.email = 'admin@prostore.com'
  AND NOT EXISTS (
      SELECT 1 FROM audit_logs al WHERE al.action = 'SEED_INIT' AND al.entity_id = 'V2'
  );

INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, metadata)
SELECT u.id, 'ORDER_CREATED', 'ORDER', o.id::text, '{"status":"PENDING","totalPrice":148.35}'::jsonb
FROM orders o
JOIN users u ON o.user_id = u.id
WHERE u.email = 'user@prostore.com' AND o.status = 'PENDING' AND o.total_price = 148.35
  AND NOT EXISTS (
      SELECT 1 FROM audit_logs al WHERE al.action = 'ORDER_CREATED' AND al.entity_id = o.id::text
  );

