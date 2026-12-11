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
    password_hash VARCHAR(200) NOT NULL,   -- salted PBKDF2 hash (old SHA-256 hashes are upgraded at login)
    role          VARCHAR(20)  NOT NULL,
    active        TINYINT(1)   NOT NULL DEFAULT 1   -- 0 = deleted (kept for old prescriptions)
);

INSERT INTO pharmacist (name, phone, username, password_hash, role) VALUES
('Admin', '011-1111111', 'admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN'),
('Sarah', '011-2222222', 'sarah', '47a0df34426c6c34a4ee69b75e8a5c31872cddc43df8fbe5d84a020ca5a3c623', 'PHARMACIST');

CREATE TABLE IF NOT EXISTS customer (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(100) NOT NULL,
    phone     VARCHAR(20),
    allergies VARCHAR(200) NOT NULL DEFAULT '',   -- e.g. 'Amoxicillin, Aspirin'
    active    TINYINT(1)   NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS supplier (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    phone   VARCHAR(20),
    email   VARCHAR(100),
    address VARCHAR(200),
    active  TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS medicine (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    price       DECIMAL(10,2) NOT NULL,
    quantity    INT           NOT NULL,
    expiry_date DATE          NOT NULL,
    type        VARCHAR(20)   NOT NULL,
    extra_value DOUBLE,
    active      TINYINT(1)    NOT NULL DEFAULT 1
);

-- Every change to stock: delivery in, sale, write-off. Explains why the stock is what it is.
CREATE TABLE IF NOT EXISTS stock_movement (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    medicine_id     INT         NOT NULL,
    type            VARCHAR(20) NOT NULL,          -- OPENING, STOCK_IN, DISPENSE, WRITE_OFF
    quantity_change INT         NOT NULL,          -- + in, - out
    supplier_id     INT         NULL,              -- only for STOCK_IN
    reference       VARCHAR(100) NOT NULL DEFAULT '',  -- invoice no, receipt no or reason
    username        VARCHAR(50) NOT NULL,
    created_at      DATETIME    NOT NULL,
    FOREIGN KEY (medicine_id) REFERENCES medicine(id),
    FOREIGN KEY (supplier_id) REFERENCES supplier(id)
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
    doctor_name   VARCHAR(100) NOT NULL DEFAULT '',   -- empty = over-the-counter sale
    FOREIGN KEY (customer_id)   REFERENCES customer(id),
    FOREIGN KEY (pharmacist_id) REFERENCES pharmacist(id)
);

CREATE TABLE IF NOT EXISTS prescription_item (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    prescription_id INT NOT NULL,
    medicine_id     INT NOT NULL,
    quantity        INT NOT NULL,
    unit_price      DECIMAL(10,2) NOT NULL DEFAULT 0,
    FOREIGN KEY (prescription_id) REFERENCES prescription(id) ON DELETE CASCADE,
    FOREIGN KEY (medicine_id)     REFERENCES medicine(id)
);

-- One bill (with payment) for each prescription
CREATE TABLE IF NOT EXISTS bill (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    prescription_id INT NOT NULL UNIQUE,
    receipt_no      VARCHAR(30) NOT NULL UNIQUE,
    subtotal        DECIMAL(10,2) NOT NULL,
    discount_type   VARCHAR(10)   NOT NULL DEFAULT 'NONE',
    discount_value  DECIMAL(10,2) NOT NULL DEFAULT 0,
    discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    tax_rate        DECIMAL(5,2)  NOT NULL DEFAULT 0,
    tax_amount      DECIMAL(10,2) NOT NULL DEFAULT 0,
    total           DECIMAL(10,2) NOT NULL,
    payment_method  VARCHAR(20)   NOT NULL,
    reference       VARCHAR(40),
    amount_paid     DECIMAL(10,2) NOT NULL,
    change_given    DECIMAL(10,2) NOT NULL DEFAULT 0,
    paid_at         DATETIME NOT NULL,
    FOREIGN KEY (prescription_id) REFERENCES prescription(id) ON DELETE CASCADE
);

-- A simple record of what users did in the system
CREATE TABLE IF NOT EXISTS activity_log (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL,
    action     VARCHAR(30)  NOT NULL,
    details    VARCHAR(200) NOT NULL,
    created_at DATETIME     NOT NULL
);

INSERT INTO customer (name, phone, allergies) VALUES
('Ali Hassan', '012-3456789', ''),
('Mei Ling',   '016-9876543', 'Amoxicillin');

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
('Old Antacid',         3.00,  10, '2026-01-15', 'TABLET',    10),
('Amoxicillin 500mg',   1.00,  40, DATE_ADD(CURDATE(), INTERVAL 20 DAY), 'TABLET', 10);

-- Which supplier supplies which medicine
INSERT INTO supplier_medicine (supplier_id, medicine_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 7),
(2, 4), (2, 5), (2, 6), (2, 1);

-- Sample sales of the last few days (so the dashboard has data to show)
INSERT INTO prescription (customer_id, pharmacist_id, date_issued, doctor_name) VALUES
(1, 2, DATE_SUB(NOW(), INTERVAL 6 DAY), ''),
(2, 1, DATE_SUB(NOW(), INTERVAL 5 DAY), 'Dr. Lim Wei Ming'),
(1, 2, DATE_SUB(NOW(), INTERVAL 4 DAY), ''),
(2, 2, DATE_SUB(NOW(), INTERVAL 2 DAY), ''),
(1, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), ''),
(2, 2, DATE_SUB(NOW(), INTERVAL 1 HOUR), 'Dr. Aisyah Rahman');

INSERT INTO prescription_item (prescription_id, medicine_id, quantity, unit_price) VALUES
(1, 1, 2, 5.00), (1, 5, 1, 12.00),
(2, 6, 2, 10.50), (2, 2, 1, 12.00),
(3, 3, 2, 25.00),
(4, 4, 2, 9.00), (4, 1, 1, 5.00),
(5, 5, 2, 12.00),
(6, 1, 4, 5.00), (6, 6, 1, 10.50);

INSERT INTO bill (prescription_id, receipt_no, subtotal, discount_type, discount_value, discount_amount,
                  tax_rate, tax_amount, total, payment_method, reference, amount_paid, change_given, paid_at) VALUES
(1, CONCAT('RCP-', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 6 DAY), '%Y%m%d'), '-00001'), 22.00, 'NONE', 0, 0.00,
    0, 0.00, 22.00, 'CASH', '', 30.00, 8.00, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2, CONCAT('RCP-', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 5 DAY), '%Y%m%d'), '-00002'), 33.00, 'PERCENT', 10, 3.30,
    0, 0.00, 29.70, 'CARD', 'AP123456', 29.70, 0.00, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, CONCAT('RCP-', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 4 DAY), '%Y%m%d'), '-00003'), 50.00, 'AMOUNT', 5, 5.00,
    6, 2.70, 47.70, 'BANK_TRANSFER', 'DN2026120401', 47.70, 0.00, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(4, CONCAT('RCP-', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 2 DAY), '%Y%m%d'), '-00004'), 23.00, 'NONE', 0, 0.00,
    6, 1.38, 24.38, 'EWALLET', 'TNG55512345', 24.38, 0.00, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, CONCAT('RCP-', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 1 DAY), '%Y%m%d'), '-00005'), 24.00, 'NONE', 0, 0.00,
    0, 0.00, 24.00, 'CASH', '', 50.00, 26.00, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, CONCAT('RCP-', DATE_FORMAT(DATE_SUB(NOW(), INTERVAL 1 HOUR), '%Y%m%d'), '-00006'), 30.50, 'PERCENT', 5, 1.53,
    0, 0.00, 28.97, 'CARD', 'AP778899', 28.97, 0.00, DATE_SUB(NOW(), INTERVAL 1 HOUR));

INSERT INTO activity_log (username, action, details, created_at) VALUES
('admin', 'LOGIN', 'admin logged in', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
('sarah', 'PAYMENT', 'Receipt sold to Mei Ling, RM 28.97 (Card)', DATE_SUB(NOW(), INTERVAL 1 HOUR));


-- Stock history for the sample data: the opening stock a week ago, then every sample sale.
-- Opening stock = stock now + what was sold since, so the history adds up to the stock now.
INSERT INTO stock_movement (medicine_id, type, quantity_change, supplier_id, reference, username, created_at)
SELECT m.id, 'OPENING',
       m.quantity + COALESCE((SELECT SUM(pi.quantity) FROM prescription_item pi WHERE pi.medicine_id = m.id), 0),
       NULL, 'Opening stock', 'admin', DATE_SUB(NOW(), INTERVAL 7 DAY)
FROM medicine m;

INSERT INTO stock_movement (medicine_id, type, quantity_change, supplier_id, reference, username, created_at)
SELECT pi.medicine_id, 'DISPENSE', -pi.quantity, NULL, b.receipt_no, ph.username, p.date_issued
FROM prescription_item pi
JOIN prescription p ON pi.prescription_id = p.id
JOIN pharmacist ph  ON p.pharmacist_id = ph.id
JOIN bill b         ON b.prescription_id = p.id;
