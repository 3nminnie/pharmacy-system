# GUI integration notes (Sharwin's part)

**Purpose:** my GUI files in `src/pharmacy/gui` call your classes. For everything to
compile, the names below must be EXACTLY the same (spelling, capital letters,
package, parameter order, return type). If you need to change any of them,
message me first - I only have to edit one line on my side.

All your classes must be in these packages:
`pharmacy.model`, `pharmacy.dao`, `pharmacy.service`, `pharmacy.gui`

---

## 1. Alvin - model + MedicinePanel + PharmacyApp

**Pharmacist** (extends Person) - constructor parameter ORDER matters:
```java
public Pharmacist(int id, String name, String phone,
                  String username, String passwordHash, String role)

int    getId()
String getName()
String getPhone()
String getUsername()
String getPasswordHash()
String getRole()          // from Person.getRole()
```

**Supplier** - constructor parameter ORDER matters:
```java
public Supplier(int id, String name, String phone, String email, String address)

int    getId()
String getName()
String getPhone()
String getEmail()
String getAddress()
```

**Medicine** (abstract) - used by the Dashboard:
```java
int     getQuantity()
boolean isExpired()       // from interface Expirable
```

**Role values** - exactly these two strings, UPPERCASE: `"ADMIN"` and `"PHARMACIST"`

**MedicinePanel** (gui):
```java
public class MedicinePanel extends JPanel implements Refreshable
public MedicinePanel()    // no-argument constructor
```

**PharmacyApp** (gui, the main class) must open my login screen first:
```java
SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
```

---

## 2. Chew Hui En - DAO classes

Every DAO needs a **no-argument constructor**.

**SupplierDAO**
```java
List<Supplier> findAll()
void           insert(Supplier s)
void           update(Supplier s)
void           delete(int id)
```

**PharmacistDAO**
```java
List<Pharmacist> findAll()
void             insert(Pharmacist p)
void             update(Pharmacist p)
void             delete(int id)
```

**MedicineDAO**, **CustomerDAO**, **PrescriptionDAO** (Dashboard only counts them):
```java
List<...> findAll()       // List<Medicine> / List<Customer> / List<Prescription>
```

Method names must be exactly `findAll`, `insert`, `update`, `delete`
(not getAll / add / save / remove).
They may `throws SQLException` - my code already handles that.

---

## 3. Lee Lin Yao - service classes + 2 panels

**BusinessException**
```java
public class BusinessException extends Exception
```
Its message (`getMessage()`) is shown to the user as-is, so write it nicely,
e.g. "Invalid username or password".

**AuthService**
```java
public AuthService()                                   // no-argument constructor
public Pharmacist login(String username, String password) throws BusinessException
```
`login` must return the logged-in `Pharmacist`, and throw `BusinessException`
if the username or password is wrong.

**PasswordUtil**
```java
public static String hash(String plainPassword)        // static, SHA-256
```

**CustomerPanel** and **PrescriptionPanel** (gui):
```java
public class CustomerPanel extends JPanel implements Refreshable
public CustomerPanel()            // no-argument constructor
public class PrescriptionPanel extends JPanel implements Refreshable
public PrescriptionPanel()        // no-argument constructor
```

---

## 4. Everyone - interface you must implement (mine)

```java
package pharmacy.gui;
public interface Refreshable { void refresh(); }
```
`MedicinePanel`, `CustomerPanel` and `PrescriptionPanel` must `implements Refreshable`
and put "reload the table from the database" inside `refresh()`.
MainFrame calls it every time the user opens that tab.

You can also reuse my helpers in `GuiUtil` (e.g. `GuiUtil.showError(this, "...")`,
`GuiUtil.createButton("Save")`, `GuiUtil.styleTable(table)`) so all screens look the same.

---

## Quick checklist (tick before uploading)

- [ ] Package line at the top matches the folder (`package pharmacy.dao;` etc.)
- [ ] Constructor parameter order for `Pharmacist` and `Supplier` is as above
- [ ] DAO method names are `findAll / insert / update / delete`
- [ ] Role strings are `"ADMIN"` and `"PHARMACIST"`
- [ ] All panels have a no-argument constructor and implement `Refreshable`
- [ ] `PharmacyApp` starts with `new LoginFrame().setVisible(true)`

---

## For Sharwin only (not for the group)

- Upload ONLY the 7 files in `src/pharmacy/gui/`.
- `_stubs_do_not_commit/` = fake versions of the others' classes, just so I can compile
  and test my GUI before they upload. Never commit it.
- Compile once everyone has uploaded:
      javac -cp "lib/*" -d out $(find src -name "*.java")
      java  -cp "out;lib/*" pharmacy.gui.PharmacyApp     (use ":" instead of ";" on Mac/Linux)
- Test with stubs: `javac -d build $(find src _stubs_do_not_commit -name "*.java")`
