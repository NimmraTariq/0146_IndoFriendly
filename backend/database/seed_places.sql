-- Initial 20 Yogyakarta-area places for IndoFriendly Local Guide (SRS Section 6.3, Appendix C-04).
-- Run after schema.sql, seed.sql, and seed_admin.php. Safe to run multiple times (idempotent by name + category).
USE indofriendly;

SET @admin := (SELECT id FROM users WHERE role = 'ADMIN' ORDER BY id LIMIT 1);
SET @now := UTC_TIMESTAMP();

INSERT INTO places (category_id, created_by, name, address, area, description, price_level, country_or_cuisine, taste_tag, opening_hours, contact_info, created_at, updated_at)
SELECT c.id, @admin, v.name, v.address, v.area, v.description, v.price_level, v.country, v.taste, v.hours, v.contact, @now, @now
FROM (
  SELECT 'Budget Groceries' cat, 'Pasar Gamping' name, 'Jl. Wates KM 5, Ambarketawang, Gamping' address, 'Sleman' area, 'Traditional morning market near UMY offering fresh vegetables, fruit, rice, and spices at affordable student prices.' description, 'BUDGET' price_level, 'Indonesia' country, NULL taste, '05:00-14:00' hours, NULL contact UNION ALL
  SELECT 'Budget Groceries', 'Pasar Beringharjo', 'Jl. Margo Mulyo No. 16, Ngupasan', 'Yogyakarta', 'Historic central market selling fresh produce, Indonesian herbs, spices, snacks, and everyday essentials.', 'BUDGET', 'Indonesia', NULL, '08:30-21:00', NULL UNION ALL
  SELECT 'Budget Groceries', 'Super Indo Godean', 'Jl. Godean KM 4.5, Banyuraden, Gamping', 'Sleman', 'Neighborhood supermarket with regular discounts on fresh produce, eggs, rice, and household goods.', 'BUDGET', 'Indonesia', NULL, '07:00-22:00', NULL UNION ALL
  SELECT 'Budget Groceries', 'Mirota Kampus UGM', 'Jl. C. Simanjuntak No. 70, Terban', 'Yogyakarta', 'Student-favorite supermarket carrying affordable groceries, snacks, stationery, and daily necessities.', 'BUDGET', 'Indonesia', NULL, '08:00-21:30', NULL UNION ALL
  SELECT 'Imported Groceries', 'Super Indo Kaliurang', 'Jl. Kaliurang KM 6.2, Condongcatur', 'Sleman', 'Supermarket carrying an imported aisle with international sauces, pasta, cereals, and seasonings.', 'MODERATE', 'International', NULL, '07:00-22:00', NULL UNION ALL
  SELECT 'Imported Groceries', 'Lotte Grosir Yogyakarta', 'Jl. Ring Road Utara, Maguwoharjo, Depok', 'Sleman', 'Wholesale supermarket stocking Korean snacks, noodles, sauces, bulk rice, and imported pantry staples.', 'MODERATE', 'Korea', 'savory', '08:00-21:00', NULL UNION ALL
  SELECT 'Imported Groceries', 'Toko Bumbu Timur Tengah Al-Barokah', 'Jl. Nyai Ahmad Dahlan, Ngampilan', 'Yogyakarta', 'Specialty shop selling dates, basmati rice, cardamom, olive oil, and Middle Eastern and South Asian cooking spices.', 'MODERATE', 'Middle East', 'spicy', '09:00-20:00', NULL UNION ALL
  SELECT 'Imported Groceries', 'Papaya Fresh Gallery Yogyakarta', 'Jl. Kaliurang KM 5.5, Caturtunggal, Depok', 'Sleman', 'Japanese-style supermarket offering imported Japanese and East Asian sauces, tofu, snacks, and bakery items.', 'PREMIUM', 'Japan', 'savory', '09:00-21:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Buy)', 'Hamzah Batik (Mirota Batik)', 'Jl. Margo Mulyo No. 9, Malioboro', 'Yogyakarta', 'Iconic Malioboro store offering batik shirts, dresses, kebaya, traditional Javanese accessories, and cultural souvenirs.', 'MODERATE', 'Indonesia', NULL, '08:00-21:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Buy)', 'Batik Danar Hadi Yogyakarta', 'Jl. Laksda Adisucipto No. 157, Caturtunggal', 'Sleman', 'Established batik house featuring hand-drawn and stamped batik attire suitable for formal ceremonies and campus events.', 'PREMIUM', 'Indonesia', NULL, '09:00-21:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Buy)', 'Pasar Beringharjo Batik Center', 'Jl. Margo Mulyo No. 16, Malioboro', 'Yogyakarta', 'Large traditional batik market with stalls selling budget-friendly batik shirts, skirts, and fabrics.', 'BUDGET', 'Indonesia', NULL, '09:00-17:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Rent)', 'Sewa Kebaya & Beskap Griya Paes', 'Jl. Tamansiswa No. 88, Mergangsan', 'Yogyakarta', 'Rental studio offering kebaya, Javanese beskap, and batik sets for university graduations and cultural nights.', 'BUDGET', 'Indonesia', NULL, '09:00-18:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Rent)', 'Rumah Kebaya & Kostum Tradisional Jogja', 'Jl. Affandi (Gejayan) No. 25, Depok', 'Sleman', 'Traditional attire rental for kebaya, regional Indonesian costumes, and formal student event outfits.', 'MODERATE', 'Indonesia', NULL, '09:00-19:00', NULL UNION ALL
  SELECT 'Cultural Clothing (Rent)', 'Chingu Hanbok Rental Jogja', 'Jl. Pandega Karya No. 18, Kaliurang KM 5.6', 'Sleman', 'Hanbok rental shop offering Korean traditional outfits for cultural showcases and campus photography.', 'MODERATE', 'Korea', NULL, '10:00-20:00', NULL UNION ALL
  SELECT 'Restaurants', 'Warung Bu Ageng', 'Jl. Tirtodipuran No. 13, Mantrijeron', 'Yogyakarta', 'Popular Javanese restaurant serving home-style dishes such as nasi campur, bacem, and traditional Indonesian drinks.', 'MODERATE', 'Indonesia', 'savory', '11:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'Gudeg Yu Djum Wijilan', 'Jl. Wijilan No. 167, Panembahan', 'Yogyakarta', 'Well-known Yogyakarta eatery serving traditional sweet jackfruit stew (gudeg) with krecek, egg, and chicken.', 'BUDGET', 'Indonesia', 'sweet', '06:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'Saffron Indian & Pakistani Restaurant', 'Jl. Prawirotaman No. 24, Brontokusuman', 'Yogyakarta', 'Halal South Asian restaurant serving biryani, curry, dal, and freshly baked naan bread.', 'MODERATE', 'India', 'spicy', '11:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'Al-Jazeera Middle East Restaurant', 'Jl. Seturan Raya No. 12, Caturtunggal, Depok', 'Sleman', 'Middle Eastern restaurant serving mandi rice, shawarma, hummus, grilled dishes, and Arabic tea.', 'MODERATE', 'Middle East', 'savory', '10:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'Chingu Korean Fan Cafe', 'Jl. Pandega Karya No. 18, Kaliurang KM 5.6', 'Sleman', 'Student-friendly Korean cafe serving tteokbokki, bibimbap, ramyeon, and Korean fried chicken.', 'BUDGET', 'Korea', 'spicy', '10:00-22:00', NULL UNION ALL
  SELECT 'Restaurants', 'RamenYA! Pakuwon Mall Jogja', 'Jl. Ring Road Utara, Condongcatur, Depok', 'Sleman', 'Halal-certified Japanese ramen restaurant offering chicken ramen, donburi, and gyoza.', 'MODERATE', 'Japan', 'savory', '10:00-22:00', NULL
) v
JOIN categories c ON c.name = v.cat
WHERE @admin IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM places existing
    WHERE existing.name = v.name AND existing.category_id = c.id
  );
