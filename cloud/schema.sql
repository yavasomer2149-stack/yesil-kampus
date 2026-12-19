-- Yeşil Kampüs D1 (SQLite) şeması ve başlangıç verisi. Tekrar çalıştırmak güvenlidir.
CREATE TABLE IF NOT EXISTS universities (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL UNIQUE,
  city TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS users (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  email TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  full_name TEXT NOT NULL,
  university_id INTEGER REFERENCES universities(id),
  faculty TEXT,
  role TEXT NOT NULL DEFAULT 'USER',
  habits TEXT NOT NULL DEFAULT '{}',
  created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS activities (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  code TEXT NOT NULL UNIQUE,
  category TEXT NOT NULL,
  name TEXT NOT NULL,
  unit TEXT NOT NULL,
  factor_kg REAL NOT NULL,
  emoji TEXT NOT NULL,
  step REAL NOT NULL DEFAULT 1,
  habit_key TEXT,
  habit_values TEXT,
  sort_order INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS entries (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  activity_id INTEGER NOT NULL REFERENCES activities(id),
  entry_date TEXT NOT NULL,
  quantity REAL NOT NULL,
  co2_kg REAL NOT NULL,
  updated_at TEXT NOT NULL,
  UNIQUE (user_id, activity_id, entry_date)
);
CREATE INDEX IF NOT EXISTS entries_date ON entries(entry_date);
CREATE INDEX IF NOT EXISTS users_uni ON users(university_id);

INSERT OR IGNORE INTO universities (name, city) VALUES ('Bandırma Onyedi Eylül Üniversitesi', 'Balıkesir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Balıkesir Üniversitesi', 'Balıkesir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Çanakkale Onsekiz Mart Üniversitesi', 'Çanakkale');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Bursa Uludağ Üniversitesi', 'Bursa');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Bursa Teknik Üniversitesi', 'Bursa');
INSERT OR IGNORE INTO universities (name, city) VALUES ('İstanbul Üniversitesi', 'İstanbul');
INSERT OR IGNORE INTO universities (name, city) VALUES ('İstanbul Teknik Üniversitesi', 'İstanbul');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Boğaziçi Üniversitesi', 'İstanbul');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Yıldız Teknik Üniversitesi', 'İstanbul');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Marmara Üniversitesi', 'İstanbul');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Ankara Üniversitesi', 'Ankara');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Orta Doğu Teknik Üniversitesi', 'Ankara');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Hacettepe Üniversitesi', 'Ankara');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Gazi Üniversitesi', 'Ankara');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Ege Üniversitesi', 'İzmir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Dokuz Eylül Üniversitesi', 'İzmir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('İzmir Yüksek Teknoloji Enstitüsü', 'İzmir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Kocaeli Üniversitesi', 'Kocaeli');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Sakarya Üniversitesi', 'Sakarya');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Eskişehir Teknik Üniversitesi', 'Eskişehir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Anadolu Üniversitesi', 'Eskişehir');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Akdeniz Üniversitesi', 'Antalya');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Pamukkale Üniversitesi', 'Denizli');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Manisa Celal Bayar Üniversitesi', 'Manisa');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Selçuk Üniversitesi', 'Konya');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Erciyes Üniversitesi', 'Kayseri');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Atatürk Üniversitesi', 'Erzurum');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Karadeniz Teknik Üniversitesi', 'Trabzon');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Ondokuz Mayıs Üniversitesi', 'Samsun');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Çukurova Üniversitesi', 'Adana');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Trakya Üniversitesi', 'Edirne');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Tekirdağ Namık Kemal Üniversitesi', 'Tekirdağ');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Kütahya Dumlupınar Üniversitesi', 'Kütahya');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Süleyman Demirel Üniversitesi', 'Isparta');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Muğla Sıtkı Koçman Üniversitesi', 'Muğla');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Aydın Adnan Menderes Üniversitesi', 'Aydın');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Fırat Üniversitesi', 'Elazığ');
INSERT OR IGNORE INTO universities (name, city) VALUES ('İnönü Üniversitesi', 'Malatya');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Dicle Üniversitesi', 'Diyarbakır');
INSERT OR IGNORE INTO universities (name, city) VALUES ('Gaziantep Üniversitesi', 'Gaziantep');
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('car_km', 'TRANSPORT', 'Otomobil', 'km', 0.17, '🚗', 1, 'transport', 'car,mixed', 0);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('taxi_km', 'TRANSPORT', 'Taksi', 'km', 0.2, '🚕', 1, 'transport', 'car,mixed', 1);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('bus_km', 'TRANSPORT', 'Otobüs / servis', 'km', 0.1, '🚌', 1, 'transport', 'bus,mixed', 2);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('motorcycle_km', 'TRANSPORT', 'Motosiklet', 'km', 0.11, '🏍️', 1, 'transport', 'motorcycle,mixed', 3);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('train_km', 'TRANSPORT', 'Tren / raylı sistem', 'km', 0.035, '🚆', 1, 'transport', 'mixed', 4);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('walk_km', 'TRANSPORT', 'Yürüyüş / bisiklet', 'km', 0, '🚲', 1, 'transport', 'walk,mixed', 5);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('coffee_cup', 'FOOD', 'Kahve', 'fincan', 0.21, '☕', 1, 'coffee', '1-2,3+', 6);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('tea_cup', 'FOOD', 'Çay', 'bardak', 0.02, '🍵', 1, 'tea', 'yes', 7);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('red_meat_meal', 'FOOD', 'Kırmızı etli öğün', 'öğün', 3, '🥩', 1, 'diet', 'meat,mixed', 8);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('chicken_meal', 'FOOD', 'Tavuklu öğün', 'öğün', 1, '🍗', 1, 'diet', 'meat,mixed', 9);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('veg_meal', 'FOOD', 'Vejetaryen öğün', 'öğün', 0.5, '🥗', 1, 'diet', 'vegetarian,mixed', 10);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('fast_food', 'FOOD', 'Paket / fast food', 'porsiyon', 1.5, '🍔', 1, NULL, NULL, 11);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('plastic_bottle', 'FOOD', 'Pet şişe su', 'şişe', 0.08, '🧴', 1, 'plastic', 'yes', 12);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('phone_charge', 'ENERGY', 'Telefon şarjı', 'şarj', 0.006, '📱', 1, NULL, NULL, 13);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('laptop_hour', 'ENERGY', 'Bilgisayar kullanımı', 'saat', 0.025, '💻', 1, NULL, NULL, 14);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('ac_hour', 'ENERGY', 'Klima / ısıtıcı', 'saat', 0.6, '❄️', 1, 'ac', 'yes', 15);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('shower_min', 'ENERGY', 'Sıcak duş', 'dakika', 0.05, '🚿', 5, NULL, NULL, 16);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('washing_load', 'ENERGY', 'Çamaşır makinesi', 'yıkama', 0.35, '🧺', 1, NULL, NULL, 17);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('cigarette', 'WASTE', 'Sigara', 'adet', 0.014, '🚬', 1, 'smoking', 'yes', 18);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('paper_cup', 'WASTE', 'Karton bardak', 'adet', 0.11, '🥤', 1, NULL, NULL, 19);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('plastic_bag', 'WASTE', 'Plastik poşet', 'adet', 0.033, '🛍️', 1, NULL, NULL, 20);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('print_page', 'WASTE', 'Kâğıt çıktı', 'sayfa', 0.005, '🖨️', 5, NULL, NULL, 21);
INSERT OR IGNORE INTO activities (code, category, name, unit, factor_kg, emoji, step, habit_key, habit_values, sort_order) VALUES ('recycled_item', 'WASTE', 'Geri dönüşüme atılan', 'adet', -0.03, '♻️', 1, NULL, NULL, 22);
