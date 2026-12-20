<div align="center">

# 🏥 MediCare+ | Healthcare Management System
### MediCare+ Portal — Role-Based Desktop Application

**A role-based desktop application connecting hospital administration, patients, and doctors through one shared PostgreSQL database.**

<p>
  <img src="https://img.shields.io/badge/Java-Desktop%20Application-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/JavaFX-26.0.1-2F6B9A?style=for-the-badge&logo=java&logoColor=white" alt="JavaFX">
  <img src="https://img.shields.io/badge/PostgreSQL-Database-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL">
  <img src="https://img.shields.io/badge/Scene%20Builder-UI%20Design-8A2BE2?style=for-the-badge" alt="Scene Builder">
</p>

<p>
  <img src="https://img.shields.io/badge/Architecture-Layered-0E8A7A?style=flat-square">
  <img src="https://img.shields.io/badge/Reports-PDF-success?style=flat-square&logo=adobeacrobatreader&logoColor=white">
  <img src="https://img.shields.io/badge/Database-Shared%20%26%20Centralized-4169E1?style=flat-square">
</p>

[✨ Features](#-key-features) · [🖥️ Portals](#-application-portals) · [🧱 Architecture](#-application-architecture) · [🗄️ Database](#️-database-design) · [⚙️ Setup](#️-getting-started) · [📸 Screenshots](#-application-preview)

</div>

---

## 📌 About the Project

**MediCare+ Portal** is a JavaFX-based Healthcare Management System designed to bring essential hospital workflows into one desktop application. It provides dedicated interfaces for **Administrators, Patients, and Doctors**, while keeping their information synchronized through a shared PostgreSQL database.

The system brings together patient and doctor records, appointment scheduling, service-based billing, payment tracking, doctor earnings, profile management, and PDF reporting. Its interface follows a consistent MediCare+ visual identity, with animated transitions, dashboard cards, charts, and role-specific navigation.

> **Core idea:** one application, three role-based portals, and one shared source of data.

## ✨ Key Features

<table>
<tr>
<td width="50%" valign="top">

### 🔐 Authentication & Accounts
- Separate Admin, Patient, and Doctor entry points.
- Patient and Doctor registration and login.
- Unique usernames enforced by the database.
- Passwords stored as salted PBKDF2 hashes.
- Session-aware portal navigation.
- Account deletion handled through shared business logic.

</td>
<td width="50%" valign="top">

### 📊 Dashboards & Live Data
- Role-specific dashboard summaries.
- Billing-status pie charts and appointment-status bar charts.
- Admin data refreshes in the background every **3 seconds**.
- Live tables preserve the selected record while refreshing.
- Changes made in one portal are reflected in the relevant views.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🗓️ Appointments
- Patients can book appointments and update or cancel their own **Pending** appointments; completed or cancelled appointments are locked.
- Doctors can review their assigned appointments, cancel Pending appointments, or mark them Completed once the scheduled appointment time has started. Doctors cannot change appointment dates or times.
- Admin can manage all appointment records.
- Appointment types include Consultation, Surgery, Follow-up, and Checkup.
- Past dates and unavailable doctor time slots are rejected.
- Surgery scheduling applies a three-hour availability block.

</td>
<td width="50%" valign="top">

### 💳 Billing & Doctor Earnings
- Bills can be created by Patients, Doctors, and Admin.
- Service selection fills in the configured price.
- Bills are tracked as **Paid** or **Unpaid**.
- Patients can use the in-app simulated Pay action.
- Only paid bills contribute to revenue and doctor earnings.
- Doctors can view earnings by service; Admin can compare earnings across doctors.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 👤 Profiles & Photos
- Patients and Doctors can manage their profile information.
- Profile photos can be uploaded, viewed, changed, or removed.
- Patient profiles include contact and medical details such as email, address, blood group, and medical notes; Doctor profiles include professional and contact details.
- Profile information and photos are stored in the shared database.
- Account deletion is available from the respective portal.

</td>
<td width="50%" valign="top">

### 📄 PDF Reports
- Admin hospital overview report.
- Patient personal report.
- Doctor personal report.
- Reports include relevant profile details, summaries, appointments, and billing or earnings information.
- Users choose where to save the generated PDF.

</td>
</tr>
</table>

## 🖥️ Application Portals

### 1. 🛡️ Admin Portal

The Admin portal provides centralized management and oversight of the healthcare system.

| Section | Capabilities |
|---|---|
| **Dashboard Overview** | Patient and doctor totals, appointment and bill counts, paid revenue, billing-status chart, appointment-status chart. |
| **Patient Management** | Add, view, update, delete, and search patient records. |
| **Doctor Management** | Add, view, update, delete, and search doctor records. |
| **Appointments Management** | Manage appointments across the system and monitor their statuses. |
| **Billing Management** | Create, update, search, and delete bills; mark eligible unpaid bills as paid. |
| **Doctor Earnings** | Review each doctor's paid-bill count, earned amount, and pending amount. |
| **Hospital PDF Report** | Export a consolidated report containing system summaries and records. |

**Live administration:** Admin screens that use live refresh re-read database records every three seconds on a background thread, so the interface remains responsive.

### 2. 🧑‍⚕️ Patient Portal

Patients can manage their own healthcare activity without accessing other patients' private records.

| Section | Capabilities |
|---|---|
| **My Dashboard** | View appointment count, bill count, total billed amount, and unpaid amount. |
| **My Profile** | View and update personal details, manage profile photo, generate a PDF report, or delete the account. |
| **My Appointments** | Select a doctor and appointment type, book a time, add a reason, review appointments, and update or cancel Pending bookings. |
| **My Bills** | Create a bill from the available service list, view the automatically populated amount, use the simulated Pay action, and review bill history. |

### 3. 🩺 Doctor Portal

Doctors can manage their professional profile, appointments, and bill-linked earnings.

| Section | Capabilities |
|---|---|
| **My Dashboard** | View appointment activity and earnings summaries. |
| **My Profile** | Update professional and contact information, manage profile photo, generate a PDF report, or delete the account. |
| **My Appointments** | View assigned appointments and patient details; cancel Pending appointments or mark them Completed after their scheduled start time. |
| **My Earnings** | Review bills associated with the doctor, see the service title and payment status, create eligible bills, and remove unpaid bills where permitted. |

---

## 🔄 How the Application Works

The following diagram summarizes the role-based flow and the shared database model.

```mermaid
flowchart TD
    A([Launch MediCare+]) --> B{Choose a portal}
    B --> C[Admin]
    B --> D[Patient]
    B --> E[Doctor]

    C --> F[Admin Login]
    D --> G{Login or Sign Up}
    E --> H{Login or Sign Up}

    F --> I[Admin Dashboard]
    G --> J[Patient Dashboard]
    H --> K[Doctor Dashboard]

    I --> L[Manage patients, doctors, appointments, billing and earnings]
    J --> M[Manage profile, appointments and bills]
    K --> N[Manage profile, appointments and earnings]

    L <--> DB[(Shared PostgreSQL Database)]
    M <--> DB
    N <--> DB
```

### 🔁 Shared-data workflow

```mermaid
flowchart LR
    P[Patient action] --> DB[(PostgreSQL)]
    D[Doctor action] --> DB
    A[Admin action] --> DB
    DB --> R[Relevant portal reads updated data]
    R --> UI[Updated tables and dashboard values]
```

A record is linked using database IDs rather than names. This allows different people to have the same display name without confusing their appointments or bills.

## 🧱 Application Architecture

The codebase is organized into separate layers so that the user interface, data models, database access, and shared utilities have distinct responsibilities.

```text
healthcare-management-system-ver2/
│
├── .vscode/                  # VS Code Java launch and project settings
├── lib/                      # PostgreSQL JDBC and OpenPDF libraries
├── Project_Images/           # Application screenshots
│
├── src/
│   ├── application/          # JavaFX application entry point
│   ├── controllers/          # FXML screen controllers
│   ├── controls/             # Reusable custom JavaFX controls
│   ├── database/             # Database connection and Admin seeding
│   ├── models/               # Application data models
│   ├── reports/              # Admin, Patient and Doctor PDF reports
│   ├── services/             # Authentication and business/data logic
│   ├── styles/               # JavaFX CSS stylesheets
│   ├── utils/                # Navigation, sessions, animations, refresh, etc.
│   └── views/                # FXML layouts for application screens
│
├── .env                      # Local database credentials (not committed)
├── .gitignore
└── README.md
```

### 🧩 Main technology stack

| Technology | Role in this project |
|---|---|
| **Java** | Application logic, models, and services. |
| **JavaFX** | Desktop UI, dashboards, tables, forms, charts, and navigation. |
| **FXML** | Declarative layout for application screens. |
| **JavaFX CSS** | Styling and visual consistency across portals. |
| **Scene Builder** | Visual design and editing of FXML layouts. |
| **PostgreSQL** | Shared relational database. |
| **JDBC** | Communication between Java services and PostgreSQL. |
| **PostgreSQL JDBC Driver** | PostgreSQL connectivity (`postgresql-42.7.11.jar`). |
| **OpenPDF** | PDF report generation (`openpdf-3.0.7.jar`). |
| **VS Code** | Development environment and Java launch configuration. |

## 🗄️ Database Design

MediCare+ uses one shared PostgreSQL database for all three portals. The application code expects these six tables. The Admin's Doctor Earnings screen calculates paid and pending totals with a SQL aggregation query in `StatsService`; it does **not** depend on a separate `doctor_earnings` database view:

| Database object | Responsibility |
|---|---|
| `admins` | Administrator login credentials. |
| `patients` | Patient records, login data, profile details, and photo. |
| `doctors` | Doctor records, login data, professional details, and photo. |
| `services` | Available billable services and their configured prices. |
| `appointments` | Patient-doctor appointment details, date, time, type, and status. |
| `billing` | Bills, service and amount snapshots, payment status, and payment dates. |

### 🔗 Relationship overview

```mermaid
erDiagram
    PATIENTS ||--o{ APPOINTMENTS : books
    DOCTORS ||--o{ APPOINTMENTS : attends
    PATIENTS ||--o{ BILLING : receives
    DOCTORS ||--o{ BILLING : earns_from
    SERVICES ||--o{ BILLING : prices

    PATIENTS {
        int id PK
        string username
        string name
        string password_hash
        string email
        string contact
        binary photo
    }

    DOCTORS {
        int id PK
        string username
        string name
        string password_hash
        string specialization
        string contact
        binary photo
    }

    SERVICES {
        int id PK
        string name
        string category
        decimal price
    }

    APPOINTMENTS {
        int id PK
        int patient_id FK
        int doctor_id FK
        date appointment_date
        time appointment_time
        string appointment_type
        string status
    }

    BILLING {
        int id PK
        int patient_id FK
        int doctor_id FK
        int service_id FK
        decimal amount
        string payment_status
        timestamp paid_at
    }
```

*The diagram is a high-level relationship overview; it does not replace the database's actual constraints or full column definitions.*

### 💰 Billing and earnings rules

- A bill stores the selected service title and amount, so later service-price changes do not rewrite historical bills.
- **Paid** bills count toward revenue and doctor earnings.
- **Unpaid** bills are tracked as pending amounts, not earned revenue.
- The doctor associated with a bill receives the full bill amount; no commission split is applied.
- The Patient portal's Pay action is a simulated in-application payment flow, not a payment-gateway integration.

### 🗑️ Account deletion and historical records

Account deletion is deliberately designed to preserve financial history:

| Record | What happens when the related account is deleted |
|---|---|
| Appointments | Deleted with the account. |
| Profile and photo | Deleted with the account. |
| Paid bills | Retained; the deleted person's name is replaced by a snapshot label such as `Deleted Patient` or `Deleted Doctor`. |
| Unpaid bills | Retained, with the deleted person's foreign-key association cleared. If Admin later marks the bill as paid, the corresponding deleted-person label is populated. |

The deletion operation runs in a database transaction: it either completes fully or rolls back. This keeps historical paid revenue and doctor earnings intact. Since the account's foreign-key association is cleared, retained bills no longer appear in the deleted user's portal.

## 🎨 UI & Visual Design

The interface follows the MediCare+ design language across the role-selection, authentication, and portal screens.

- **Typography:** Montserrat.
- **Start and authentication screens:** blue-to-cyan gradient panel, circular decorative elements, white form area, and rounded input fields.
- **Portal navigation:** deep-blue gradient sidebar with teal navigation buttons.
- **Content areas:** light background, white rounded cards, soft shadows, and colored table headers.
- **Dashboard visuals:** statistic cards, billing pie chart, and appointment-status bar chart.
- **Motion:** fade-in page transitions, slide-up cards, hover-grow buttons, and animated dashboard values.

### 🎨 Portal color identity

| Area | Visual accent |
|---|---|
| Patients | Blue |
| Doctors | Pink |
| Appointments | Purple |
| Billing | Green |
| Doctor Earnings | Gold |

## 🛡️ Validation, Security & Reliability

The application includes validation and safeguards in the UI and service/database layers.

- Passwords are hashed using **PBKDF2WithHmacSHA256** with a random salt; plain-text passwords are not stored.
- Patient and Doctor usernames are validated and uniqueness is enforced by PostgreSQL.
- Database operations use prepared statements and try-with-resources for resource cleanup.
- User-specific portal queries are scoped to the logged-in user's ID.
- Patient and Doctor usernames are validated to 3–30 lowercase letters, digits, dots, or underscores; uniqueness is enforced separately within each role.
- Appointment validation rejects past dates, invalid booking details, and unavailable doctor time slots. Patients can choose times in five-minute increments.
- Pending surgery bookings reserve a three-hour blocking window; conflicting Pending appointments are rejected. Completed or cancelled appointments do not keep the block active.
- Profile-photo uploads reject unsupported, corrupt, or oversized images (over 2 MB).
- If an account is deleted while its portal is open, the session watcher returns the user to the start page instead of leaving a broken session.
- Account deletion and related billing updates are handled transactionally.

## 📸 Application Preview

The screenshots below are included in [`Project_Images/`](Project_Images/).

<details open>
<summary><strong>🚪 Welcome, login and registration</strong></summary>
<br>

<table>
<tr>
<td width="50%"><img src="Project_Images/1.png" alt="MediCare+ role selection screen" width="100%"><p align="center"><sub>Role selection</sub></p></td>
<td width="50%"><img src="Project_Images/2.png" alt="Admin login screen" width="100%"><p align="center"><sub>Admin login</sub></p></td>
</tr>
<tr>
<td width="50%"><img src="Project_Images/10.png" alt="Patient registration screen" width="100%"><p align="center"><sub>Patient sign up</sub></p></td>
<td width="50%"><img src="Project_Images/17.png" alt="Doctor registration screen" width="100%"><p align="center"><sub>Doctor sign up</sub></p></td>
</tr>
</table>
</details>

<details open>
<summary><strong>🛡️ Admin portal</strong></summary>
<br>

<table>
<tr>
<td width="50%"><img src="Project_Images/3.png" alt="Admin dashboard" width="100%"><p align="center"><sub>Dashboard overview</sub></p></td>
<td width="50%"><img src="Project_Images/4.png" alt="Patient management" width="100%"><p align="center"><sub>Patient management</sub></p></td>
</tr>
<tr>
<td width="50%"><img src="Project_Images/5.png" alt="Doctor management" width="100%"><p align="center"><sub>Doctor management</sub></p></td>
<td width="50%"><img src="Project_Images/6.png" alt="Appointment management" width="100%"><p align="center"><sub>Appointment management</sub></p></td>
</tr>
<tr>
<td width="50%"><img src="Project_Images/7.png" alt="Billing management" width="100%"><p align="center"><sub>Billing management</sub></p></td>
<td width="50%"><img src="Project_Images/8.png" alt="Doctor earnings" width="100%"><p align="center"><sub>Doctor earnings</sub></p></td>
</tr>
</table>
</details>

<details open>
<summary><strong>🧑‍⚕️ Patient portal</strong></summary>
<br>

<table>
<tr>
<td width="50%"><img src="Project_Images/12.png" alt="Patient dashboard" width="100%"><p align="center"><sub>Patient dashboard</sub></p></td>
<td width="50%"><img src="Project_Images/13.1.png" alt="Patient profile" width="100%"><p align="center"><sub>Patient profile</sub></p></td>
</tr>
<tr>
<td width="50%"><img src="Project_Images/14.png" alt="Patient appointments" width="100%"><p align="center"><sub>My appointments</sub></p></td>
<td width="50%"><img src="Project_Images/15.png" alt="Patient bills" width="100%"><p align="center"><sub>My bills</sub></p></td>
</tr>
</table>
</details>

<details open>
<summary><strong>🩺 Doctor portal</strong></summary>
<br>

<table>
<tr>
<td width="50%"><img src="Project_Images/19.png" alt="Doctor dashboard" width="100%"><p align="center"><sub>Doctor dashboard</sub></p></td>
<td width="50%"><img src="Project_Images/20.png" alt="Doctor profile" width="100%"><p align="center"><sub>Doctor profile</sub></p></td>
</tr>
<tr>
<td width="50%"><img src="Project_Images/21.png" alt="Doctor appointments" width="100%"><p align="center"><sub>My appointments</sub></p></td>
<td width="50%"><img src="Project_Images/22.png" alt="Doctor earnings" width="100%"><p align="center"><sub>My earnings</sub></p></td>
</tr>
</table>
</details>

---

## ⚙️ Getting Started

### 📋 Prerequisites

Install and configure the following before running the application:

- **JDK** compatible with your installed JavaFX SDK.
- **JavaFX SDK 26.0.1**.
- **Visual Studio Code** with the Java Extension Pack.
- **PostgreSQL** database server and pgAdmin (or another PostgreSQL client).
- **Scene Builder** (optional for running; useful for editing FXML screens).

The project already includes these libraries in `lib/`:

- `postgresql-42.7.11.jar`
- `openpdf-3.0.7.jar`

### 1️⃣ Clone the repository

```bash
git clone https://github.com/syedaayan1083-dotcom/healthcare-management-system-ver2.git
cd healthcare-management-system-ver2
```

Open the project folder containing `src/`, `lib/`, and `.vscode/` in VS Code.

### 2️⃣ Configure PostgreSQL

Create a PostgreSQL database and initialize it with the MediCare+ schema, constraints, indexes, `doctor_earnings` view, and service price-list data required by the application.

> **Database setup note:** this repository does not currently include a `.sql` schema/initialization script. Before launching the application, initialize PostgreSQL with the required tables, constraints, indexes, and service-price records described in the [Database Design](#️-database-design) section. The `doctor_earnings` totals are calculated by application SQL; no separate database view is required.

### 3️⃣ Configure database credentials

Create a `.env` file in the project root (the same folder as `src/`) with:

```env
DB_URL=jdbc:postgresql://localhost:5432/YOUR_DATABASE_NAME
DB_USER=YOUR_POSTGRES_USERNAME
DB_PASSWORD=YOUR_POSTGRES_PASSWORD
```

Replace the example values with your local PostgreSQL details.

**Important:** `.env` contains credentials. Keep it private, do not commit it, and do not share it publicly. The repository's `.gitignore` is configured to ignore `.env`.

### 4️⃣ Check the JavaFX SDK path

The checked-in VS Code launch configuration currently references this Windows JavaFX SDK path (a machine-specific path that you must change if JavaFX is installed elsewhere):

```text
D:\VsCode\Java\JavaFX_SDK\javafx-sdk-26.0.1\lib
```

If JavaFX is installed elsewhere on your computer, update the JavaFX library path in:

- `.vscode/settings.json`
- `.vscode/launch.json`

Make sure the configured JDK and JavaFX SDK are compatible.

### 5️⃣ Run the application

1. Open the project in VS Code.
2. Confirm PostgreSQL is running and the `.env` values are correct.
3. Confirm the JavaFX SDK path is valid.
4. Open **Run and Debug** (`Ctrl + Shift + D`).
5. Select the `Main` launch configuration.
6. Click the green **Start Debugging** button.

The JavaFX application should open at the MediCare+ role-selection screen.

### 👤 Initial Admin account

On first launch, `AdminSeeder` creates an Admin account if the `admins` table is empty. The current default values in `src/database/AdminSeeder.java` are:

| Field | Default |
|---|---|
| Username | `admin` |
| Password | `1234` |

**Change these defaults in `AdminSeeder.java` before the first run in any non-demo environment.** The password is hashed before it is stored in PostgreSQL.

---

## 🧪 Important Business Rules

| Scenario | Application behavior |
|---|---|
| Two Patients choose the same username | The second registration is rejected by the database uniqueness constraint. |
| Two Doctors choose the same username | The second registration is rejected by the database uniqueness constraint. |
| A Patient and Doctor use the same username | Allowed because uniqueness is scoped to each person type. |
| A bill is unpaid | It contributes to pending amounts, not revenue or earned income. |
| A bill becomes paid | It contributes to revenue and the associated doctor's earnings. |
| A service price changes | Existing bills retain their saved service title and amount. |
| A Patient or Doctor deletes an account | Appointments and personal data are removed; bills are retained according to their payment status. |
| Admin deletes an account | The same historical-billing preservation rules apply. |
| A doctor is booked for surgery | Other appointments are blocked during the surgery's three-hour availability window. |
| Admin updates a record | The relevant portal reads the updated database record. |

## 📁 Project Structure at a Glance

| Folder / file | Purpose |
|---|---|
| `src/application/` | JavaFX startup and application entry point. |
| `src/controllers/` | Event handling and screen behavior. |
| `src/controls/` | Reusable JavaFX controls. |
| `src/database/` | Database connection and initial Admin seeding. |
| `src/models/` | Domain and view models. |
| `src/reports/` | PDF report builders. |
| `src/services/` | Authentication, account, appointment, billing, and portal services. |
| `src/styles/` | CSS styling. |
| `src/utils/` | Animations, sessions, navigation, image utilities, and live refresh. |
| `src/views/` | FXML layouts. |
| `lib/` | External JAR dependencies. |
| `Project_Images/` | Screenshots used in this README. |

## 🚀 Future Improvements

Potential extensions beyond the current implementation include:

- Integrating a real payment gateway instead of the simulated Pay action.
- Adding automated database backup and restore workflows.
- Introducing role-based audit logs for sensitive administrative changes.
- Packaging the desktop application for easier installation on other computers.

These are possible future enhancements, not claims about currently implemented features.

---

<div align="center">

### 💙 MediCare+ | Healthcare Management System
**Bringing healthcare workflows together — one connected system.**

<sub>Built with Java • JavaFX • PostgreSQL</sub>

</div>
