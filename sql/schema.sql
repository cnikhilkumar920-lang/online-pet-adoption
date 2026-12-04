-- ============================================================================
-- Online Pet Adoption System - MySQL Database Schema & Initial Seed Script
-- ============================================================================

CREATE DATABASE IF NOT EXISTS pet_adoption_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE pet_adoption_db;

CREATE TABLE IF NOT EXISTS users (
    email VARCHAR(120) PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    role VARCHAR(20) NOT NULL,
    salt VARCHAR(32) NOT NULL,
    password_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pets (
    id INT PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Available',
    applicant_email VARCHAR(120) NOT NULL DEFAULT '',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_pets_status (status),
    INDEX idx_pets_type (type)
);

CREATE TABLE IF NOT EXISTS activity_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    entry VARCHAR(500) NOT NULL,
    logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed default demo accounts (passwords: shelter123, adopter123, admin123)
INSERT IGNORE INTO users (email, name, role, salt, password_hash) VALUES
('shelter@gmail.com', 'Happy Paws Shelter', 'SHELTER', 'a1b2c3d4e5f60718', 'aa0d1f517c865ce745e666c94f499a3ff61a20081223972b6fbeab6ab2ba40e1'),
('rahul@example.com', 'Rahul', 'ADOPTER', '1827364554637281', '9f241d83c94d44968404616cb402c97d6869444307efea1e958d4d515240caaa'),
('admin@pet.com', 'System Admin', 'ADMIN', '9f8e7d6c5b4a3928', '343885a514bd743bc37754e61ef1b3b74108bfe063f2d40819f7e53254b42816');

-- Seed initial pets
INSERT IGNORE INTO pets (id, name, type, status, applicant_email) VALUES
(101, 'Tommy', 'Dog', 'Available', ''),
(102, 'Milo', 'Cat', 'Available', '');
