-- Seed data (SRS section 6.2). Run after schema.sql. Safe to run twice.
USE indofriendly;

INSERT IGNORE INTO categories (name, group_type, description) VALUES
 ('Budget Groceries',        'GROCERY',    'Affordable markets and shops for everyday food and household items.'),
 ('Imported Groceries',      'GROCERY',    'Shops that sell imported ingredients and products from other countries.'),
 ('Cultural Clothing (Buy)', 'CLOTHING',   'Places to buy traditional or cultural clothing.'),
 ('Cultural Clothing (Rent)','CLOTHING',   'Places to rent traditional or cultural clothing for events.'),
 ('Restaurants',             'RESTAURANT', 'Restaurants and food places, including cuisines from different countries.');
-- The admin account is created by seed_admin.php (it hashes the password).
-- The initial 20 places are loaded by seed_places.sql (run after seed_admin.php).