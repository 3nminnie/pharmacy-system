# pharmacy-system
OOP Assignment
# Pharmacy Stock & Prescription Management System

Java OOP group project (Swing GUI + MySQL + JDBC). Everyone must use the SAME names below so our parts fit together.

## 1. Tools
- JDK 21, MySQL 8, MySQL JDBC connector jar (put in `lib/`)
- DB name: `pharmacy_db`, user: `pharmacy_user`, password: `pharmacy123`

## 2. Folder structure (upload ONLY into your own folder)

```
pharmacy-system/
├── src/pharmacy/
│   ├── model/      -> Alvin
│   ├── dao/        -> Chew Hui En
│   ├── service/    -> Lee Lin Yao
│   └── gui/        -> Sharwin Rajan (+ 3 panels, see section 4)
├── sql/            -> Chew Hui En (schema.sql)
├── test/           -> Lee Lin Yao
├── lib/            -> JDBC jar
└── report/
    ├── hui-en/  lin-yao/  sharwin/  alvin/   -> report sections + screenshots
```

All Java files start with `package pharmacy.model;` (or `dao`, `service`, `gui`) to match the folder.

## 3. Database tables (Hui En)
`pharmacist`, `customer`, `supplier`, `medicine`, `supplier_medicine`, `prescription`, `prescription_item`

Medicine has a `type` column (TABLET / SYRUP / INJECTION) and an `extra_value` column (tablets per strip, volume in ml, or dose in mg).

## 4. Class list and owners

| Layer | Class / Interface | Notes | Owner |
|---|---|---|---|
| model | `Person` (abstract) | id, name, phone; abstract `getRole()` | Alvin |
| model | `Customer` extends Person | | Alvin |
| model | `Pharmacist` extends Person | username, password hash, role | Alvin |
| model | `Medicine` (abstract) | id, name, price, quantity, expiryDate; abstract `calculatePrice()` and `getStorageInstruction()` | Alvin |
| model | `Tablet`, `Syrup`, `Injection` extend Medicine | override both abstract methods (polymorphism) | Alvin |
| model | `Supplier` | | Alvin |
| model | `Prescription` | has many items (composition) | Alvin |
| model | `PrescriptionItem` | | Alvin |
| model | `Expirable` (interface) | e.g. `isExpired()` | Alvin |
| dao | `DBConnection` | one place for the JDBC connection | Hui En |
| dao | `MedicineDAO`, `SupplierDAO`, `CustomerDAO`, `PharmacistDAO`, `PrescriptionDAO` | CRUD with PreparedStatement | Hui En |
| service | `BusinessException` | custom exception | Lin Yao |
| service | `PasswordUtil` | SHA-256 hashing | Lin Yao |
| service | `Validator` | input checks | Lin Yao |
| service | `AuthService` | login, roles | Lin Yao |
| service | `InventoryService` | add / update / delete stock rules | Lin Yao |
| service | `DispensingService` | dispense with transaction, reduce stock, block expired | Lin Yao |
| gui | `Refreshable` (interface) | `refresh()` | Sharwin |
| gui | `GuiUtil`, `LoginFrame`, `MainFrame`, `DashboardPanel`, `SupplierPanel`, `StaffPanel` | | Sharwin |
| gui | `MedicinePanel`, `PharmacyApp` (main) | | Alvin |
| gui | `CustomerPanel`, `PrescriptionPanel` | | Lin Yao |

## 5. OOP checklist (the lecturer will ask)
- Abstract classes: `Person`, `Medicine`
- Interfaces: `Expirable`, `Refreshable`
- Inheritance: Customer/Pharmacist -> Person; Tablet/Syrup/Injection -> Medicine
- Polymorphism: `calculatePrice()`, `getStorageInstruction()`, `getRole()`
- Encapsulation: private fields + getters/setters
- 3+ modules: Medicine, Supplier, Customer, Prescription, Staff

## 6. Rules
1. Pull / refresh before you start, commit when you finish.
2. Only edit your own files. Need a change in someone else's class? Message them.
3. Do not rename a class, method or table without telling the group.
4. Write clear commit messages, e.g. "Add Tablet class".
5. Deadline for your code and report part: **[date]**.
