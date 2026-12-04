<<<<<<< HEAD
# 🐾 Online Pet Adoption System (Java Swing GUI + Jakarta Servlets + MySQL JDBC)

A full-stack, role-based **Pet Adoption Management System** built in **Java 17**, combining a **Java Swing Desktop Application**, **Jakarta HTTP Servlets** (`AuthServlet`, `PetServlet`, `AdoptionServlet`, `ActivityLogServlet`), and a **Dual-Mode Persistence Layer** supporting both **MySQL (JDBC)** and **automatic local CSV/log fallback**.

---

## 📋 Table of Contents
1. [Project Architecture & Features](#-project-architecture--features)
2. [Review 1 Issues Resolved](#-review-1-issues-resolved)
3. [Marking Rubric Alignment](#-marking-rubric-alignment)
4. [Project Structure](#-project-structure)
5. [Database Setup Guide (MySQL + Local Fallback)](#-database-setup-guide-mysql--local-fallback)
6. [How to Compile & Run](#-how-to-compile--run)
7. [Demo Accounts & REST/Servlet API Reference](#-demo-accounts--restservlet-api-reference)
8. [OOP Concepts Demonstrated](#-oop-concepts-demonstrated)
9. [Team Members & Contributions](#-team-members--contributions)

---

## 🏗️ Project Architecture & Features

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         PRESENTATION LAYER                              │
│  ┌──────────────────────────────┐   ┌────────────────────────────────┐  │
│  │   Java Swing Desktop GUI     │   │  Jakarta Servlet Web Portal    │  │
│  │   (petAdoption.java)         │   │  (webapp/index.html + Servlets)│  │
│  │  • Role-Based Portal UI      │   │  • AuthServlet (/api/auth/*)   │  │
│  │  • ModernUI SaaS Dashboard   │   │  • PetServlet (/api/pets)      │  │
│  │  • Search & Status Filter    │   │  • AdoptionServlet             │  │
│  │  • CSV Report Export         │   │  • ActivityLogServlet          │  │
│  └──────────────┬───────────────┘   └───────────────┬────────────────┘  │
└─────────────────┼───────────────────────────────────┼───────────────────┘
                  │     Embedded WebBridgeServer      │
                  └─────────────────┬─────────────────┘
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                     BUSINESS & SECURITY LAYER (core/)                   │
│  • User (Salted SHA-256 Auth) -> Shelter, Adopter, Admin                │
│  • Pet Lifecycle: Available ──(Apply)──▶ Pending ──(Approve)──▶ Adopted │
│  • NotificationThread (Multithreaded background notifications)          │
└───────────────────────────────────┬─────────────────────────────────────┘
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                   DUAL-MODE DATA ACCESS LAYER (database/)               │
│  • PetDAO, UserDAO, ActivityLogDAO                                      │
│  • Mode 1 (When configured): MySQL 8+ via JDBC (pet_adoption_db)        │
│  • Mode 2 (Zero-setup offline): Persistent CSV & Logs (data/*.csv)      │
└─────────────────────────────────────────────────────────────────────────┘
```

### Key Capabilities
- **Role-Based Authentication & Access Control (RBAC)**: Users log in before accessing any controls. Each role sees only its authorized actions:
  - **Shelter (`SHELTER`)**: List new pets (`Available`), edit pet name/species, remove `Available` pets.
  - **Adopter (`ADOPTER`)**: Apply for `Available` pets (`Available` → `Pending`), withdraw own `Pending` applications (`Pending` → `Available`).
  - **Admin (`ADMIN`)**: Approve `Pending` applications (`Pending` → `Adopted`) or reject them (`Pending` → `Available`).
  - **All Authenticated Users**: Change account password, send background notifications (`NotificationThread`), search/filter pets, view live adoption stats, and export CSV reports.
- **Hybrid Desktop + Web Portal**: Launching the Swing desktop app automatically starts the embedded Servlet-compatible HTTP server on `http://localhost:8080`, allowing both desktop and browser portals to stay synchronized in real time.

---

## ✅ Review 1 Issues Resolved

| # | Review 1 Observation | Resolution Implemented |
|---|----------------------|------------------------|
| **1** | *Clicking Apply or Approve logs an action, but the pet remains marked Available.* | Implemented state transitions in `Adopter.applyForPet()` (`Available` → `Pending` + records applicant email), `Admin.approvePet()` (`Pending` → `Adopted`), and `Admin.rejectPet()` (`Pending` → `Available`), persisted via `petDAO.update()`. |
| **2** | *Data is not persistent. Closing the application loses newly added pets and adoption activity.* | Replaced volatile `ArrayList`-only storage with dual-mode persistent DAOs (`PetDAO`, `UserDAO`, `ActivityLogDAO`) backed by MySQL JDBC (`pet_adoption_db`) or local disk files (`data/pets.csv`, `data/users.csv`, `data/activity.log`). |
| **3** | *Database credentials are hardcoded. Remove from source control and rotate credentials.* | Removed hardcoded credentials from `DatabaseConnection.java`. Credentials are now loaded strictly from environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`) or a gitignored `db.properties` file (`db.properties.example` provided). |
| **4** | *Input validation is incomplete: Invalid numeric IDs can cause exceptions.* | Added strict validation in `Pet` constructor, Swing forms, and Servlets for positive unique numeric Pet IDs, valid pet names/species, email formatting, password length, non-editable `JTable` cells, and status transition guards. |
| **5** | *No actual role-based authentication exists. All role-specific buttons are available in the same window.* | Added login/registration dialogs with salted SHA-256 password hashing and dynamic role-based UI rendering so only the logged-in user's permitted buttons appear, along with a **Logout / Switch Role** option. |

---

## 🏆 Marking Rubric Alignment

1. **Servlet Implementation (10 Marks)**:
   - `servlet/AppContextListener.java`: `@WebListener` initializing shared DAOs in `ServletContext`.
   - `servlet/AuthServlet.java`: Handles `/api/auth/login`, `/api/auth/register`, `/api/auth/change-password`, `/api/auth/me`, and `/api/auth/logout` with `HttpSession`.
   - `servlet/PetServlet.java`: RESTful `GET`, `POST`, `PUT`, and `DELETE` endpoints on `/api/pets` with search/status filtering and `SHELTER` authorization checks.
   - `servlet/AdoptionServlet.java`: Handles `/api/adoptions` (`apply`, `withdraw`, `approve`, `reject`) and triggers `NotificationThread`.
   - `servlet/ActivityLogServlet.java`: Exposes persistent audit logs on `/api/logs`.
   - `servlet/StatusServlet.java`: Exposes live storage engine status (`MySQL JDBC` vs `Local Persistent CSV`) on `/api/status`.
   - Configured via `webapp/WEB-INF/web.xml` and `pom.xml` (`war` packaging).
2. **Code Quality & Execution (5 Marks)**:
   - Clean separation across `core/`, `database/`, `servlet/`, `webapp/`, `sql/`, and `test/` packages, thread-safe DAO operations, zero hardcoded secrets, and 10 automated JUnit 5 tests (`test/PetAdoptionJUnitTest.java`, runnable via `mvn test`) plus a zero-dependency standalone test runner (`test/PetAdoptionTest.java`).
3. **Innovation / Extra Effort (2 Marks)**:
   - Pure Java2D `ModernUI` design system (split-screen auth with quick-fill demo pills, dark sidebar, KPI stat cards, adoption ratio bar, custom rounded pill status badges, and styled modal dialogs).
   - Modern Servlet Web Portal with **Light/Dark Theme toggle**, **Card Grid / Table View switch**, offline **SVG Analytics Charts** (adoption status donut + species bar chart), filterable audit console, in-app password rotation, and CSV report export.
=======
# 🐾 Online Pet Adoption System

A desktop **Pet Adoption Management System** built in **Java (Swing GUI)**. It simulates how a pet shelter, an adopter and an admin interact during the adoption process — listing pets, applying for adoption, approving requests and sending notifications.

The project is mainly built to demonstrate core **Object-Oriented Programming (OOP)** concepts in Java: inheritance, encapsulation, polymorphism, generics, interfaces, the DAO pattern and multithreading.

---

## ✨ Features

| Role | Action | What happens |
|------|--------|--------------|
| 🏠 **Shelter** | *List Pet* | Enter a Pet ID, name and species → the pet is added to the table with status `Available` |
| 🙋 **Adopter** | *Apply* | Select a pet in the table → an adoption application is logged |
| 🛡️ **Admin** | *Approve* | Select a pet in the table → the adoption is approved and logged |
| 🔔 **System** | *Send Notification* | Starts a background thread that "sends" a notification without freezing the GUI |

- **Pet table** – shows every pet (ID, Name, Species, Status) in the centre of the window
- **Activity log** – right-hand panel that records every action with a role tag (`[SHELTER]`, `[ADOPTER]`, `[ADMIN]`, `[THREAD]`)
- **Sample data** – starts with two pets: *Tommy* (Dog) and *Milo* (Cat)
- **In-memory storage** – data is kept in `ArrayList`s while the app runs (no database setup needed)

---

## 🛠️ Tech Stack

- **Language:** Java (JDK 8 or newer)
- **GUI:** Java Swing (`JFrame`, `JTable`, `JTextArea`, `JOptionPane`)
- **Storage:** In-memory `ArrayList` via DAO classes
- **Optional:** MySQL + JDBC (`DatabaseConnection.java`, not used by the current GUI)
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929

---

## 📁 Project Structure

```
<<<<<<< HEAD
online-pet-adoption-main/
├── petAdoption.java                  # Main Swing GUI application & embedded server launcher
├── ui/
│   └── ModernUI.java                 # Pure Java2D modern UI design system (cards, pills, charts)
├── pom.xml                           # Maven build configuration (WAR + Jetty + MySQL JDBC)
├── db.properties.example             # Sample local database config template
├── .gitignore                        # Excludes .class, out/, target/, data/, db.properties
├── sql/
│   └── schema.sql                    # MySQL database, tables, indexes & demo seed script
├── core/
│   ├── User.java                     # Base user class with salted SHA-256 hash fields
│   ├── Adopter.java                  # extends User -> applyForPet()
│   ├── Shelter.java                  # extends User -> listPet()
│   ├── Admin.java                    # extends User -> approvePet(), rejectPet()
│   ├── Pet.java                      # Pet model with validation & status constants
│   ├── DataStore.java                # Generic collection wrapper DataStore<T>
│   ├── NotificationThread.java       # Background thread with Swing-safe GUI callback
│   ├── JsonHelper.java               # Zero-dependency JSON serializer/parser
│   └── WebBridgeServer.java          # Embedded HTTP server mirroring Servlet endpoints
├── database/
│   ├── DatabaseOperations.java       # Generic CRUD interface
│   ├── DatabaseConnection.java       # Env-var & db.properties JDBC connection manager
│   ├── PetDAO.java                   # Dual-mode MySQL JDBC + CSV Pet DAO
│   ├── UserDAO.java                  # Dual-mode MySQL JDBC + CSV User DAO
│   └── ActivityLogDAO.java           # Dual-mode MySQL JDBC + File Activity Log DAO
├── servlet/
│   ├── AppContextListener.java       # ServletContext lifecycle listener
│   ├── AuthServlet.java              # /api/auth/* Jakarta Servlet
│   ├── PetServlet.java               # /api/pets Jakarta Servlet
│   ├── AdoptionServlet.java          # /api/adoptions Jakarta Servlet
│   ├── ActivityLogServlet.java       # /api/logs Jakarta Servlet
│   └── StatusServlet.java            # /api/status Storage Mode Jakarta Servlet
├── webapp/
│   ├── index.html                    # Responsive Web Portal frontend
│   └── WEB-INF/
│       └── web.xml                   # Jakarta Servlet deployment descriptor
└── test/
    ├── PetAdoptionJUnitTest.java     # JUnit 5 test suite (10 tests via `mvn test`)
    └── PetAdoptionTest.java          # Standalone zero-dependency test runner
=======
online-pet-adoption/
├── petAdoption.java              # Main class – builds the Swing GUI and wires the buttons
├── core/                         # Business / model classes
│   ├── User.java                 # Base class (name, email, role)
│   ├── Adopter.java              # extends User → applyForPet()
│   ├── Shelter.java              # extends User → listPet()
│   ├── Admin.java                # extends User → approvePet()
│   ├── Pet.java                  # Pet model (id, name, type, status)
│   ├── DataStore.java            # Generic container class DataStore<T>
│   └── NotificationThread.java   # extends Thread → background notifications
└── database/                     # Data access layer
    ├── DatabaseOperations.java   # Generic interface: add / update / delete / getById
    ├── PetDAO.java               # Stores pets in a static ArrayList
    ├── UserDAO.java              # Stores users in an ArrayList
    └── DatabaseConnection.java   # MySQL JDBC connection helper (optional)
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
```

---

<<<<<<< HEAD
## 🗄️ Database Setup Guide (MySQL + Local Fallback)

The application supports **two storage modes** automatically:
- **Mode A — MySQL 8.0+ via JDBC** (used whenever `DB_URL`, `DB_USER`, `DB_PASSWORD` or `db.properties` is configured and MySQL Connector/J is present).
- **Mode B — Zero-Setup Persistent CSV/Log Mode** (used automatically if MySQL is not configured, saving data to `data/pets.csv`, `data/users.csv`, and `data/activity.log`).

### Step 1: Create the MySQL Database & User
Open **MySQL Workbench** or **MySQL Command Line Client** as `root` and run `sql/schema.sql`, or execute:

```sql
SOURCE sql/schema.sql;

-- Create a dedicated application user (recommended instead of root)
CREATE USER IF NOT EXISTS 'petuser'@'localhost' IDENTIFIED BY 'YourStrongPassword@123';
GRANT ALL PRIVILEGES ON pet_adoption_db.* TO 'petuser'@'localhost';
FLUSH PRIVILEGES;
```

### Step 2: Configure Database Credentials (Without Hardcoding)
Choose **either** method:

- **Option 1 — Using `db.properties` (Local File, Ignored by Git):**
  ```powershell
  Copy-Item db.properties.example db.properties
  ```
  Edit `db.properties`:
  ```properties
  db.url=jdbc:mysql://localhost:3306/pet_adoption_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
  db.user=petuser
  db.password=YourStrongPassword@123
  ```

- **Option 2 — Using PowerShell Environment Variables:**
  ```powershell
  $env:DB_URL="jdbc:mysql://localhost:3306/pet_adoption_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
  $env:DB_USER="petuser"
  $env:DB_PASSWORD="YourStrongPassword@123"
  ```

### Step 3: Download MySQL Connector/J (If running via `javac` without Maven)
1. Download `mysql-connector-j-8.3.0.jar` (or any MySQL Connector/J 8.x `.jar`) and place it in a `lib/` folder inside the project directory.
2. Include `lib\mysql-connector-j-8.3.0.jar` in your `-cp` classpath when running `java` (see below). When connected, the Swing window header and Web Portal badge will display **`Storage: MySQL JDBC (MySQL)`**.

---

## 🚀 How to Compile & Run

### 1. Run Swing GUI + Embedded Servlet Web Portal (Offline CSV Mode)
```powershell
javac -d out petAdoption.java ui\*.java core\*.java database\*.java
java -cp out petAdoption
```
- Log in on the Swing desktop window, or click **Open Web Portal (Servlet)** (`http://localhost:8080`) to interact via the browser simultaneously.

### 2. Run Swing GUI + MySQL JDBC Mode
```powershell
javac -d out petAdoption.java ui\*.java core\*.java database\*.java
java -cp "out;lib\mysql-connector-j-8.3.0.jar" petAdoption
```

### 3. Run Automated Tests (Maven JUnit 5 or Standalone)
```powershell
# Option A: Run 10 JUnit 5 tests with Maven
mvn test

# Option B: Standalone test runner (no Maven needed)
javac -d out petAdoption.java ui\*.java core\*.java database\*.java test\PetAdoptionTest.java
java -cp out test.PetAdoptionTest
```

### 4. Build WAR & Run on Jetty / Tomcat (Maven)
```powershell
mvn clean package
# Generates target/online-pet-adoption.war for Apache Tomcat 10+
# Or start directly using the embedded Jetty plugin:
mvn jetty:run
# If port 8080 is already in use (e.g., Swing app is running), use another port:
mvn jetty:run "-Djetty.http.port=8081"
```

---

## 🔐 Demo Accounts & REST/Servlet API Reference

### Seeded Demo Accounts
| Role | Email | Default Password | Authorized Capabilities |
|------|-------|------------------|-------------------------|
| **Shelter** | `shelter@gmail.com` | `shelter123` | List new pets, edit pet details, remove `Available` pets |
| **Adopter** | `rahul@example.com` | `adopter123` | Apply for `Available` pets, withdraw own `Pending` applications |
| **Admin** | `admin@pet.com` | `admin123` | Approve (`Adopted`) or reject (`Available`) `Pending` applications |

### Jakarta Servlet Endpoints
| Endpoint | Method | Role Required | Description |
|----------|--------|---------------|-------------|
| `/api/auth/login` | `POST` | Public | Authenticates user credentials and creates session |
| `/api/auth/register` | `POST` | Public | Registers a new `ADOPTER` or `SHELTER` account |
| `/api/auth/change-password` | `POST` | Authenticated | Rotates salt & SHA-256 hash for current user |
| `/api/auth/me` | `GET` | Authenticated | Returns active user profile & role |
| `/api/auth/logout` | `POST` | Authenticated | Invalidates user session |
| `/api/pets` | `GET` | Public | Lists pets with optional `?q=` search & `?status=` filter |
| `/api/pets` | `POST` | `SHELTER` | Lists a new pet (`Available`) |
| `/api/pets` | `PUT` | `SHELTER` | Updates existing pet name and species |
| `/api/pets?id={id}` | `DELETE` | `SHELTER` | Removes an `Available` pet |
| `/api/adoptions` | `POST` | `ADOPTER` / `ADMIN` | Executes `apply`, `withdraw`, `approve`, or `reject` transitions |
| `/api/logs` | `GET` | Public | Fetches persistent timestamped audit logs |
| `/api/status` | `GET` | Public | Reports active storage mode (`MySQL JDBC` or `Local Persistent CSV`) |

---

## 🧠 OOP Concepts Demonstrated

| OOP Principle | Implementation in Project |
|---------------|---------------------------|
| **Encapsulation** | Private fields with validation in `Pet` and `User` exposed via controlled getters/setters (`setStatus`, `setCredentials`). |
| **Inheritance** | `Adopter`, `Shelter`, and `Admin` extend `User` and inherit common attributes and authentication metadata. |
| **Polymorphism** | Role subclasses override `showDetails()` and are dispatched dynamically via `instanceof` and polymorphic DAO handling. |
| **Abstraction & Interfaces** | `DatabaseOperations<T>` defines a generic CRUD contract implemented by `PetDAO` and `UserDAO`. |
| **Generics** | `DatabaseOperations<T>` and `DataStore<T>` provide type-safe reusable abstractions. |
| **Multithreading** | `NotificationThread extends Thread` dispatches asynchronous notifications without blocking the Swing Event Dispatch Thread (EDT). |

---

## 👥 Team Members & Contributions

| S. No. | Student Name | Admission Number | Role & Module Contribution |
|--------|--------------|------------------|----------------------------|
| 1 | **Nikhil Kumar Chaubey** | `25SCSE1010415` | Core OOP Models, Role-Based Authentication & Security (`core/`, `UserDAO`) |
| 2 | **Pragyan Gaur** | `25SCSE1020605` | Java Swing Desktop GUI, `ModernUI` Design System & Report Export (`petAdoption.java`, `ui/`) |
| 3 | **Atharv Tiwari** | `25SCSE1010426` | Jakarta HTTP Servlets, Web Portal Frontend & Analytics Charts (`servlet/`, `webapp/`) |
| 4 | **Abhay Yadav** | `25SCSE1010110` | MySQL JDBC Persistence, SQL Schema & Automated Testing (`database/`, `sql/`, `test/`) |
=======
## 🧠 OOP Concepts Used

| Concept | Where it's used |
|---------|-----------------|
| **Encapsulation** | `Pet` and `User` keep fields `private`/`protected` and expose them through getters |
| **Inheritance** | `Adopter`, `Shelter` and `Admin` all extend `User` and call `super(...)` |
| **Polymorphism (overriding)** | Each subclass overrides `showDetails()`; objects are stored as `User` and cast to the specific role |
| **Abstraction / Interface** | `DatabaseOperations<T>` defines the CRUD contract that every DAO must follow |
| **Generics** | `DatabaseOperations<T>` and `DataStore<T>` work with any type |
| **DAO Pattern** | `PetDAO` / `UserDAO` separate data handling from GUI logic |
| **Multithreading** | `NotificationThread extends Thread` runs work in the background with `Thread.sleep()` |
| **Event handling** | Swing `ActionListener` lambdas on each button |

---

## 🚀 How to Run

### 1. Prerequisites
- Java JDK 8+ installed → check with:
  ```bash
  java -version
  javac -version
  ```

### 2. Clone the repository
```bash
git clone https://github.com/cnikhilkumar920-lang/online-pet-adoption.git
cd online-pet-adoption
```

### 3. Compile
```bash
javac -d out petAdoption.java core/*.java database/*.java
```

### 4. Run
```bash
java -cp out petAdoption
```

> 💡 You can also open the folder in **VS Code / IntelliJ / Eclipse** and run `petAdoption.java` directly.

---

## 🖥️ How to Use

1. Launch the app – a window opens with the pet table, activity log and four buttons.
2. Click **Shelter: List Pet** → enter ID, name and species to add a new pet.
3. Select a row in the table and click **Adopter: Apply** to apply for that pet.
4. Select a row and click **Admin: Approve** to approve the adoption.
5. Click **Send Notification** → watch the terminal; a background thread prints the notification steps over ~3 seconds while the GUI stays responsive.

---

## 🗄️ Optional: MySQL Setup

The project includes `database/DatabaseConnection.java` for connecting to MySQL using JDBC. It is **not used by the current version** (which runs fully in memory), but if you want to extend the project:

1. Create a database:
   ```sql
   CREATE DATABASE pet_adoption_db;
   ```
2. Add the MySQL Connector/J `.jar` to your classpath.
3. Update the URL, username and password in `DatabaseConnection.java`.

> ⚠️ **Don't commit real database passwords to GitHub.** Use environment variables or a local config file that is listed in `.gitignore`.

---

## 🔮 Future Improvements

- Update the pet's **status** (`Available` → `Pending` → `Adopted`) when an adopter applies and the admin approves
- Show notification messages inside the GUI instead of only in the terminal
- Input validation (e.g. non-numeric or duplicate Pet IDs)
- Connect the DAOs to MySQL for permanent storage
- Login screen with role-based access
- Search / filter pets by species or status
- Remove compiled `.class` files from the repo and add a `.gitignore`

---

## 👤 Author

**Nikhil Kumar** – [@cnikhilkumar920-lang](https://github.com/cnikhilkumar920-lang)

---

## 📄 License

This project is open-source and available for educational purposes.
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
