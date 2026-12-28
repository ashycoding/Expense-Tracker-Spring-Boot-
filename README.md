# ExpenseFlow — Personal Expense Tracker

A production-ready personal expense tracking and analytics web application built with **Java 21**, **Spring Boot 3.5**, **Spring Data JPA**, **Thymeleaf**, and **Chart.js**, featuring both a modern responsive web UI and a validated **REST API** (`/api/expenses`).

## Live Demo

- **Web App & API (Render):** _Add your deployed Render URL here once live_
- **Health Check:** `<LIVE_URL>/actuator/health`

## Key Features

- **Full Expense CRUD** with exact **`BigDecimal`** monetary precision (`precision=12, scale=2`) and server-side **Bean Validation**.
- **Search, Filter, Sort & Pagination** — search across **both** description and category, filter by category and date range, sort by date/amount/category/description, with paginated results.
- **Analytics Dashboard** — KPI cards (Total Spent, Most Recent, Highest Expense, Top Category), Chart.js Doughnut & chronological monthly Bar charts (`YearMonth`-ordered), category share table, and safe empty-state handling.
- **REST API (`/api/expenses`)** — paginated JSON listing, summary endpoint, full CRUD, and consistent structured error responses (`400`, `404`, `500`).
- **Safe CSV Export (`/export/csv`)** — RFC 4180 quoting with spreadsheet formula-injection neutralization (CWE-1236).
- **Hardened HTTP Practices** — destructive delete uses `POST /delete/{id}` (no destructive `GET`), centralized `@ControllerAdvice` error pages, `open-in-view=false`, non-root Docker image, and `/actuator/health` readiness endpoint.
- **Persistent Dark Mode** — theme preference saved via `localStorage` with theme-aware Chart.js colors.
- **Multi-Database Ready** — runs zero-config with **H2** (local/demo/tests), **MySQL** (`mysql` profile), or **PostgreSQL** (`prod` profile).

## Architecture

```mermaid
flowchart LR
    U["Browser\n(Thymeleaf + Chart.js)"] -->|"MVC Forms & Views"| MC["ExpenseController"]
    C["API Client / Postman"] -->|"JSON REST"| AC["ExpenseApiController\n(/api/expenses)"]
    MC --> S["ExpenseService\n(BigDecimal · Aggregates · CSV)"]
    AC --> S
    S --> R["ExpenseRepository\n(Spring Data JPA)"]
    R --> DB[("H2 / MySQL / PostgreSQL")]
```

## REST API Endpoints

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/expenses` | Paginated search/filter (`keyword`, `category`, `from`, `to`, `sort`, `dir`, `page`, `size`) |
| `GET` | `/api/expenses/summary` | Total, average, count, category totals, chronological monthly totals, highlights |
| `GET` | `/api/expenses/{id}` | Retrieve a single expense (`404` if missing) |
| `POST` | `/api/expenses` | Create expense with Bean Validation (`201 Created`) |
| `PUT` | `/api/expenses/{id}` | Update expense |
| `DELETE` | `/api/expenses/{id}` | Delete expense (`204 No Content`) |
| `GET` | `/export/csv` | Download formula-safe CSV export |
| `GET` | `/actuator/health` | Service health check |

## Local Development

### Prerequisites
- **Java 21+**
- Maven (or included `./mvnw` wrapper)

### 1. Run with Zero Config (H2 + Sample Data)

```bash
./mvnw spring-boot:run
```

Open **http://localhost:8081** — 10 realistic sample expenses are automatically seeded when the database is empty.

### 2. Run with Local MySQL

```bash
export SPRING_PROFILES_ACTIVE=mysql
export MYSQL_URL="jdbc:mysql://localhost:3306/expense_tracker"
export MYSQL_USER="root"
export MYSQL_PASSWORD="your-password"
./mvnw spring-boot:run
```

### 3. Run with Docker

```bash
docker build -t expenseflow .
docker run -p 8080:8080 expenseflow
```

Open **http://localhost:8080**.

## Testing

Runs JUnit 5 + Spring Boot MockMvc integration tests against an isolated in-memory H2 database:

```bash
./mvnw test
```

Verified test coverage includes empty-DB dashboard rendering, exact `BigDecimal` totals, chronological `YearMonth` sorting, description/category search, formula-safe CSV export, Bean Validation errors, `404` handling, `POST`-only delete protection, full REST API CRUD, and `/actuator/health`.

## Deployment on Render (Free Tier)

The repo includes a multi-stage [Dockerfile](Dockerfile) and [render.yaml](render.yaml) blueprint:

1. Push this repository to GitHub.
2. Open [Render Dashboard](https://dashboard.render.com/) → **New → Blueprint** → select this repo.
3. Click **Apply**.
   - **Demo mode (instant, zero setup):** Leave `SPRING_DATASOURCE_*` unset to run with auto-seeded H2.
   - **Persistent mode (recommended for real usage):** Create a free **Render PostgreSQL** database and set `SPRING_DATASOURCE_URL` (JDBC format `jdbc:postgresql://host:5432/db`), `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` in Render Environment Variables.
4. Confirm `<YOUR_RENDER_URL>/actuator/health` returns `{"status":"UP"}`.

## Tech Stack

- **Backend:** Java 21, Spring Boot 3.5.4, Spring Web, Spring Data JPA, Hibernate 6, Bean Validation, Spring Actuator
- **Frontend:** Thymeleaf, Responsive Custom CSS, Chart.js 4
- **Databases:** H2, MySQL, PostgreSQL
- **Testing & DevOps:** JUnit 5, MockMvc, Docker (multi-stage Alpine), GitHub Actions CI, Render Blueprint

## License

MIT License.
