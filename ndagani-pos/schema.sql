-- =====================================================================
-- schema.sql  -  Ndagani Agrovet POS  (MySQL 8)
-- Creates the database ndagani_pos, the four required tables, and sample data.
-- Re-running this script RESETS the database to the sample data.
--   mysql -u root -p < schema.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS ndagani_pos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ndagani_pos;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS sale_items;
DROP TABLE IF EXISTS sales;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(30) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('CASHIER','SUPERVISOR','ADMIN') NOT NULL
);

CREATE TABLE products (
    product_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    category VARCHAR(40) NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    stock INT NOT NULL,
    reorder_level INT NOT NULL
);

CREATE TABLE sales (
    sale_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    sale_time DATETIME NOT NULL,
    payment_method ENUM('CASH','MPESA') NOT NULL,
    mpesa_code VARCHAR(10),
    total DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id),
    INDEX idx_sales_time (sale_time)
);

CREATE TABLE sale_items (
    sale_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    line_total DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (sale_id, product_id),
    FOREIGN KEY (sale_id) REFERENCES sales(sale_id),
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);

-- ---------------------------------------------------------------------
-- Sample users (one per role). Passwords are PBKDF2WithHmacSHA256 salted
-- hashes, format  iterations:salt(Base64):hash(Base64).  NO plain text.
-- Generate more with:  java -cp target/classes ke.ndagani.security.PasswordHasher <password>
-- ---------------------------------------------------------------------
INSERT INTO users (username, password_hash, role) VALUES
    ('cashier1', '120000:6jPFdToFVrjkwqlKPXfa9Q==:QQUhOkNfCAdSN99LNk/gJyqaQMoAStnRDfVsZM9k9Lw=', 'CASHIER'),
    ('supervisor1', '120000:OKQvnZlkuo3yNwwznnreHw==:nFtTmW2FNKeT9AxAke5laYh2zniM/VmuPRU3Q9fIZJM=', 'SUPERVISOR'),
    ('admin', '120000:j5sC35lyyC2rXwCsklI36A==:1x5LkCcmdhQ/+FyB2KDbHSMaOoSRncJ2m/yHrKe1NT8=', 'ADMIN');

-- Sample products: 17 products in 4 categories (DAP is deliberately below its reorder level)
INSERT INTO products (name, category, unit_price, stock, reorder_level) VALUES
    ('Hybrid Maize Seed H614 (2kg)', 'Seeds', 520.00, 60, 20),
    ('Hybrid Maize Seed DK8031 (2kg)', 'Seeds', 560.00, 45, 20),
    ('Kale Collard Seed (100g)', 'Seeds', 180.00, 80, 25),
    ('Tomato Seed Money Maker (50g)', 'Seeds', 450.00, 30, 10),
    ('French Beans Seed (1kg)', 'Seeds', 650.00, 25, 10),
    ('DAP Fertiliser (50kg)', 'Fertiliser', 4800.00, 4, 20),
    ('CAN Fertiliser (50kg)', 'Fertiliser', 3600.00, 40, 15),
    ('NPK 17:17:17 Fertiliser (50kg)', 'Fertiliser', 4300.00, 22, 15),
    ('Foliar Feed Booster (1L)', 'Fertiliser', 950.00, 35, 10),
    ('Dairy Meal (70kg)', 'Animal Feeds', 2750.00, 18, 10),
    ('Layers Mash (70kg)', 'Animal Feeds', 3300.00, 25, 10),
    ('Growers Mash (70kg)', 'Animal Feeds', 3100.00, 9, 10),
    ('Pig Finisher Meal (70kg)', 'Animal Feeds', 3200.00, 12, 8),
    ('Oxytetracycline 20% (100ml)', 'Veterinary Drugs', 650.00, 40, 15),
    ('Ivermectin Dewormer (50ml)', 'Veterinary Drugs', 850.00, 28, 10),
    ('Cypermethrin Acaricide (1L)', 'Veterinary Drugs', 1250.00, 15, 8),
    ('Multivitamin Injection (100ml)', 'Veterinary Drugs', 700.00, 20, 10);
