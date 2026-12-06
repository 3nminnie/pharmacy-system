DROP DATABASE IF EXISTS pharmacy_db;
CREATE DATABASE IF NOT EXISTS pharmacy_db;
USE pharmacy_db;

CREATE USER IF NOT EXISTS 'pharmacy_user'@'localhost' IDENTIFIED BY 'pharmacy123';
GRANT ALL PRIVILEGES ON pharmacy_db.* TO 'pharmacy_user'@'localhost';

CREATE TABLE IF NOT EXISTS pharmacist (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    phone         VARCHAR(20),
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(64)  NOT NULL,
    role          VARCHAR(20)  NOT NULL
);

INSERT INTO pharmacist (name, phone, username, password_hash, role) VALUES
('Admin', '011-1111111', 'admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN'),
('Sarah', '011-2222222', 'sarah', '47a0df34426c6c34a4ee69b75e8a5c31872cddc43df8fbe5d84a020ca5a3c623', 'PHARMACIST');

CREATE TABLE IF NOT EXISTS customer (
    id    INT AUTO_INCREMENT PRIMARY KEY,
    name  VARCHAR(100) NOT NULL,
    phone VARCHAR(20)
);

CREATE TABLE IF NOT EXISTS supplier (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    phone   VARCHAR(20),
    email   VARCHAR(100),
    address VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS medicine (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    price       DECIMAL(10,2) NOT NULL,
    quantity    INT           NOT NULL,
    expiry_date DATE          NOT NULL,
    type        VARCHAR(20)   NOT NULL,
    extra_value DOUBLE
);

CREATE TABLE IF NOT EXISTS supplier_medicine (
    supplier_id INT NOT NULL,
    medicine_id INT NOT NULL,
    PRIMARY KEY (supplier_id, medicine_id),
    FOREIGN KEY (supplier_id) REFERENCES supplier(id) ON DELETE CASCADE,
    FOREIGN KEY (medicine_id) REFERENCES medicine(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS prescription (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    customer_id   INT NOT NULL,
    pharmacist_id INT NOT NULL,
    date_issued   DATETIME NOT NULL,
    FOREIGN KEY (customer_id)   REFERENCES customer(id),
    FOREIGN KEY (pharmacist_id) REFERENCES pharmacist(id)
);

CREATE TABLE IF NOT EXISTS prescription_item (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    prescription_id INT NOT NULL,
    medicine_id     INT NOT NULL,
    quantity        INT NOT NULL,
    FOREIGN KEY (prescription_id) REFERENCES prescription(id) ON DELETE CASCADE,
    FOREIGN KEY (medicine_id)     REFERENCES medicine(id)
);

INSERT INTO customer (name, phone) VALUES
('Ali Hassan', '012-3456789'),
('Mei Ling',   '016-9876543');

INSERT INTO supplier (name, phone, email, address) VALUES
('MediSupply Sdn Bhd', '03-12345678', 'sales@medisupply.com', 'Cheras, Kuala Lumpur'),
('HealthPlus Trading', '03-87654321', 'info@healthplus.com',  'Petaling Jaya, Selangor');

INSERT INTO medicine (name, price, quantity, expiry_date, type, extra_value) VALUES
('Paracetamol 500mg',   0.50, 200, '2027-12-31', 'TABLET',    10),
('Loratadine 10mg',     1.20,   5, '2027-06-30', 'TABLET',    10),
('Activated Charcoal',  2.50,  60, '2027-09-30', 'TABLET',    10),
('Hydrosil',            9.00,  30, '2027-05-31', 'SYRUP',    100),
('Cough Syrup',        12.00,  40, '2027-03-31', 'SYRUP',    100),
('Vitamin B12 Inj',     8.50,  25, '2028-01-31', 'INJECTION',  1),
('Old Antacid',         3.00,  10, '2026-01-15', 'TABLET',    10);
