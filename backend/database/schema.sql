-- IndoFriendly database schema (SRS section 6.1). MySQL / MariaDB, utf8mb4.
CREATE DATABASE IF NOT EXISTS indofriendly CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE indofriendly;

CREATE TABLE IF NOT EXISTS users (
  id            INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(191) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role          ENUM('ADMIN','STUDENT') NOT NULL DEFAULT 'STUDENT',
  home_country  VARCHAR(80) NULL,
  created_at    DATETIME NOT NULL,
  updated_at    DATETIME NOT NULL,
  INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS auth_tokens (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id     INT UNSIGNED NOT NULL,
  token_hash  CHAR(64) NOT NULL UNIQUE,
  expires_at  DATETIME NOT NULL,
  revoked_at  DATETIME NULL,
  created_at  DATETIME NOT NULL,
  INDEX idx_tokens_user (user_id),
  INDEX idx_tokens_expires (expires_at),
  CONSTRAINT fk_tokens_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS categories (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(100) NOT NULL UNIQUE,
  group_type  ENUM('GROCERY','CLOTHING','RESTAURANT') NOT NULL,
  description VARCHAR(255) NOT NULL,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS places (
  id                 INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  category_id        INT UNSIGNED NOT NULL,
  created_by         INT UNSIGNED NOT NULL,
  name               VARCHAR(150) NOT NULL,
  address            VARCHAR(255) NOT NULL,
  area               VARCHAR(100) NOT NULL,
  description        TEXT NOT NULL,
  price_level        ENUM('BUDGET','MODERATE','PREMIUM') NOT NULL,
  country_or_cuisine VARCHAR(80) NULL,
  taste_tag          VARCHAR(50) NULL,
  opening_hours      VARCHAR(100) NULL,
  contact_info       VARCHAR(100) NULL,
  created_at         DATETIME NOT NULL,
  updated_at         DATETIME NOT NULL,
  INDEX idx_places_category (category_id),
  INDEX idx_places_created_by (created_by),
  INDEX idx_places_name (name),
  INDEX idx_places_price (price_level),
  INDEX idx_places_country (country_or_cuisine),
  CONSTRAINT fk_places_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT,
  CONSTRAINT fk_places_creator  FOREIGN KEY (created_by)  REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ai_explanations (
  id            INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id       INT UNSIGNED NOT NULL,
  topic         ENUM('TRANSLATION','CULTURE') NOT NULL,
  question      VARCHAR(500) NOT NULL,
  answer        TEXT NOT NULL,
  personal_note VARCHAR(500) NULL,
  created_at    DATETIME NOT NULL,
  updated_at    DATETIME NOT NULL,
  INDEX idx_ai_user_created (user_id, created_at),
  INDEX idx_ai_topic (topic),
  CONSTRAINT fk_ai_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;