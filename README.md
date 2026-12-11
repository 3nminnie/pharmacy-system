# HSLA Pharmacy – Stock & Prescription Management System

![HSLA Pharmacy logo](docs/hsla-logo.png)

A Java desktop application for HSLA Pharmacy to manage medicine stock, suppliers, customers, staff and prescriptions. Built with Java Swing and MySQL (JDBC) as a group project for BIC1224 Object-Oriented Programming at UCSI University.

## Features
- Login for admin and pharmacist accounts; passwords stored as salted PBKDF2 hashes; each user can change their own password
- Medicine stock: add, edit, delete and search tablets, syrups and injections, with expiry dates, days left to expiry, and expired / expiring-soon (30 days) / low-stock highlighting
- Stock In screen: receive deliveries from suppliers (with invoice number) and write off expired or damaged stock; every stock change is kept in a stock history
- Suppliers, and the medicines each supplier provides
- Customers with allergies, and each customer's prescription history
- Dispensing a prescription: checks stock and expiry, warns about the customer's allergies, requires a doctor's name for prescription-only medicines (injections), then bill, payment and receipt
- Stock is taken safely: the database checks there is enough left in the same statement, so stock never goes negative, even with two cashiers at once; everything is saved in one transaction (rolls back on error)
- Deleting a medicine, customer, supplier or staff account hides it but keeps old prescriptions and bills intact
- Staff management and a dashboard with stock, expiry, sales and activity overviews

Purchase orders, online payment and delivery are not included (out of scope).

## Tech
Java 17 or newer · Java Swing · MySQL 8 · JDBC (MySQL Connector/J included in `lib/`)

## How to run (Windows)
1. Install JDK 17 or newer, MySQL Server 8 and MySQL Workbench.
2. Download or clone this repository. Put the folder in a simple path such as `C:\pharmacy-system` (avoid OneDrive folders and special characters in the path).
3. Open `sql/schema.sql` in MySQL Workbench and run the whole script. It creates the `pharmacy_db` database, a local database user and sample data.
4. Make sure the MySQL service is running.
5. Double-click `run.bat`. It compiles the code and opens the app.
6. Log in with the demo account provided by the team.


Database settings are in `src/pharmacy/dao/DBConnection.java`.

## Project structure
```
src/pharmacy/
├── model/     Classes for medicines, people, suppliers and prescriptions
├── dao/       Database connection and CRUD using PreparedStatement
├── service/   Business rules, validation, login and dispensing
└── gui/       Swing windows and panels
sql/schema.sql Database tables and sample data
test/          Unit tests (PharmacyTests.java)
lib/           MySQL JDBC driver
run.bat        Compile and start the app
```

## OOP concepts used
- **Abstract classes:** `Person`, `Medicine`
- **Interfaces:** `Expirable` (with a default method `isExpiringWithin()`), `Refreshable`
- **Inheritance:** `Customer` and `Pharmacist` extend `Person`; `Tablet`, `Syrup` and `Injection` extend `Medicine`; `CashPayment`, `CardPayment`, `BankTransferPayment` and `EWalletPayment` extend `Payment`
- **Polymorphism:** `calculatePrice()`, `getStorageInstruction()`, `getRole()`, `requiresPrescription()` (only `Injection` returns true), `Payment.validate()`
- **Encapsulation:** private fields with getters and setters
- **Aggregation and composition:** `Supplier` has `Medicine`; `Prescription` is made of `PrescriptionItem`

## Team and responsibilities

| Member | Responsibility | Main files |
|---|---|---|
| Chew Hui En | MySQL database design, JDBC connection and CRUD operations; project integration and `run.bat` | `sql/schema.sql`, `src/pharmacy/dao` |
| Lee Lin Yao | Business logic, validation, login and dispensing; customer and prescription screens; tests | `src/pharmacy/service`, `CustomerPanel`, `PrescriptionPanel`, `test/PharmacyTests.java` |
| Sharwin Rajan | GUI design with Java Swing: login, main window, dashboard, supplier and staff screens | `GuiUtil`, `Refreshable`, `LoginFrame`, `MainFrame`, `DashboardPanel`, `SupplierPanel`, `StaffPanel` |
| Alvin | OOP class design, inheritance and abstraction; medicine screen and launcher | `src/pharmacy/model`, `MedicinePanel`, `PharmacyApp` |

## Course
BIC1224 Object-Oriented Programming, UCSI University, 2026.