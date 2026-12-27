-- SAMPLE places for demonstration. Names, addresses and hours are FICTIONAL examples.
-- Replace them with real places before the final demo (see SRS Appendix C-04).
-- Run after seed.sql AND after the admin account exists (seed_admin.php).
USE indofriendly;

SET @admin := (SELECT id FROM users WHERE role = 'ADMIN' ORDER BY id LIMIT 1);
SET @now := UTC_TIMESTAMP();

INSERT INTO places (category_id, created_by, name, address, area, description, price_level, country_or_cuisine, taste_tag, opening_hours, contact_info, created_at, updated_at)
SELECT c.id, @admin, v.name, v.address, v.area, v.description, v.price_level, v.country, v.taste, v.hours, v.contact, @now, @now
FROM (
  SELECT 'Budget Groceries' cat, 'Pasar Kampus Sample' name, 'Jl. Contoh No. 1' address, 'Bantul' area, 'Fresh vegetables, rice and eggs at market prices. Sample data.' description, 'BUDGET' price_level, 'Indonesia' country, NULL taste, '06:00-14:00' hours, NULL contact UNION ALL
  SELECT 'Budget Groceries', 'Toko Hemat Sample', 'Jl. Contoh No. 2', 'Sleman', 'Daily needs and instant food at low prices. Sample data.', 'BUDGET', 'Indonesia', NULL, '07:00-21:00', NULL UNION ALL
  SELECT 'Budget Groceries', 'Warung Sembako Sample', 'Jl. Contoh No. 3', 'Depok', 'Rice, cooking oil and spices in small packs. Sample data.', 'BUDGET', 'Indonesia', NULL, '06:30-20:00', NULL UNION ALL
  SELECT 'Budget Groceries', 'Mini Market Mahasiswa Sample', 'Jl. Contoh No. 4', 'Bantul', 'Student-friendly prices near campus. Sample data.', 'BUDGET', 'Indonesia', NULL, '24 hours', NULL UNION ALL
  SELECT 'Imported Groceries', 'Spice World Sample', 'Jl. Contoh No. 5', 'Sleman', 'Indian and Pakistani spices, lentils and basmati rice. Sample data.', 'MODERATE', 'India', 'spicy', '09:00-20:00', NULL UNION ALL
  SELECT 'Imported Groceries', 'Asia Mart Sample', 'Jl. Contoh No. 6', 'Depok', 'Korean and Japanese sauces, noodles and snacks. Sample data.', 'MODERATE', 'Korea', 'savory', '10:00-21:00', NULL UNION ALL
  SELECT 'Imported Groceries', 'Halal Import Sample', 'Jl. Contoh No. 7', 'Sleman', 'Middle Eastern dates, tahini and halal meat. Sample data.', 'MODERATE', 'Saudi Arabia', 'mild', '09:00-19:00', NULL UNION ALL
  SELECT 'Imported Groceries', 'African Taste Sample', 'Jl. Contoh No. 8', 'Bantul', 'Cassava flour, palm oil and dried fish. Sample data.', 'PREMIUM', 'Nigeria', 'spicy', '10:00-18:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Buy)', 'Batik Corner Sample', 'Jl. Contoh No. 9', 'Yogyakarta', 'Batik shirts and dresses for events. Sample data.', 'MODERATE', 'Indonesia', NULL, '09:00-17:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Buy)', 'Kebaya Boutique Sample', 'Jl. Contoh No. 10', 'Yogyakarta', 'Ready-made and tailored kebaya. Sample data.', 'PREMIUM', 'Indonesia', NULL, '10:00-18:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Buy)', 'Shalwar Tailor Sample', 'Jl. Contoh No. 11', 'Sleman', 'Tailor for shalwar kameez and kurta. Sample data.', 'BUDGET', 'Pakistan', NULL, '10:00-17:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Rent)', 'Sewa Kebaya Sample', 'Jl. Contoh No. 12', 'Yogyakarta', 'Rent kebaya and batik for graduation. Sample data.', 'BUDGET', 'Indonesia', NULL, '09:00-16:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Rent)', 'Wedding Wear Rental Sample', 'Jl. Contoh No. 13', 'Sleman', 'Rent saree, lehenga and sherwani. Sample data.', 'MODERATE', 'India', NULL, '10:00-17:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Rent)', 'Hanbok Rental Sample', 'Jl. Contoh No. 14', 'Depok', 'Hanbok rental for photos and events. Sample data.', 'MODERATE', 'Korea', NULL, '11:00-18:00', NULL UNION ALL
  SELECT 'Restaurants', 'Nasi Rames Sample', 'Jl. Contoh No. 15', 'Bantul', 'Rice with vegetables and side dishes. Sample data.', 'BUDGET', 'Indonesia', 'savory', '08:00-20:00', NULL UNION ALL
  SELECT 'Restaurants', 'Curry House Sample', 'Jl. Contoh No. 16', 'Sleman', 'North Indian curry and naan. Sample data.', 'MODERATE', 'India', 'spicy', '11:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'Ramen Sample', 'Jl. Contoh No. 17', 'Depok', 'Japanese ramen and gyoza. Sample data.', 'MODERATE', 'Japan', 'savory', '11:00-21:00', NULL UNION ALL
  SELECT 'Restaurants', 'Kebab Corner Sample', 'Jl. Contoh No. 18', 'Sleman', 'Turkish style kebab and hummus. Sample data.', 'BUDGET', 'Turkey', 'mild', '10:00-23:00', NULL UNION ALL
  SELECT 'Restaurants', 'Seoul Kitchen Sample', 'Jl. Contoh No. 19', 'Yogyakarta', 'Korean BBQ and kimchi stew. Sample data.', 'PREMIUM', 'Korea', 'spicy', '12:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'Sweet Tooth Cafe Sample', 'Jl. Contoh No. 20', 'Yogyakarta', 'Desserts and coffee. Sample data.', 'MODERATE', 'Indonesia', 'sweet', '10:00-22:00', NULL
) v
JOIN categories c ON c.name = v.cat;
