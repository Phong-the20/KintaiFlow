# KintaiFlow (勤怠管理・承認ワークフローシステム)

**Enterprise Attendance, Leave & Multi-Level Approval Workflow System** built to Japanese corporate standards (*Kintai Kanri*).

> Designed & engineered by **Tran The Phong (チャン・テー・フォン)** — Software Engineering @ FPT University.

---

## 🇯🇵 概要 (Japanese Overview)

**KintaiFlow** は、日本企業の勤怠管理（打刻・休憩控除・残業/深夜残業計算・有給休暇・2段階承認ワークフロー・月次締め処理・Excel/PDF出力）を想定して設計されたフルスタック業務システムです。

- **打刻・自動計算エンジン:** 出勤/退勤打刻、昼休憩（12:00–13:00）自動控除、遅刻/早退、通常残業・深夜残業（22:00〜）・休日出勤を自動集計。
- **2段階承認ワークフロー:** `社員申請 → 上長（Manager）一次承認 → 人事（HR）最終承認` のステートマシン制御、楽観的ロック（`@Version`）による同時更新防止、承認履歴（Audit Log）の完全記録。
- **月次締め（締め処理）& 帳票出力:** 月次締め後の申請/打刻ロック、Apache POI による全社月次 Excel 出力、OpenPDF による個人勤務表 PDF 出力。
- **多言語対応 (i18n):** UI を **日本語 / English / Tiếng Việt** でワンクリック切り替え可能。

---

## 🇬🇧 Key Features (18 Core Enterprise Modules)

1. **Authentication & 3-Tier RBAC:** Stateless JWT (Access + Refresh Token) with `EMPLOYEE`, `MANAGER`, and `HR_ADMIN` roles.
2. **Daily Attendance (Dakoku):** Real-time Check-in / Check-out with duplicate punch protection and notes.
3. **Japanese Overtime Calculation Engine:** Auto-deducts lunch break, computes late minutes (with grace period), early leave, regular OT, night OT (22:00–05:00), and weekend/national holiday OT.
4. **Leave, OT & Correction Requests:** Supports `PAID_LEAVE`, `HALF_DAY_AM/PM` (*Hankyu*), `SICK_LEAVE`, `UNPAID_LEAVE`, `OVERTIME`, `WFH`, and `ATTENDANCE_CORRECTION`.
5. **Validation & Balance Guard:** Prevents overlapping leave dates, enforces working-day counting (excluding weekends & Japanese national holidays), and validates annual leave balance.
6. **Multi-Level Approval State Machine:** `PENDING_MANAGER` ➔ `PENDING_HR` ➔ `APPROVED` / `REJECTED` / `CANCELLED` with `@Version` optimistic locking and full `ApprovalHistory` audit trail.
7. **HR Administration & Monthly Closing (*Shime*):** Manage employees, departments, Japanese national holidays, and lock monthly attendance records.
8. **Enterprise Reporting:** Export company-wide monthly summary (`.xlsx`) and personal attendance timesheet (`.pdf`).
9. **Interactive Dashboard & i18n:** Department OT/late analytics chart (Recharts) with instant **EN / 日本語 / VI** switching.

---

## 🛠️ Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.4, Spring Security 6 (JWT), Spring Data JPA, Flyway, Bean Validation |
| **Database** | PostgreSQL 16 (Docker/Prod), H2 PostgreSQL-mode (Local Dev & Tests) |
| **Reports & Docs** | Apache POI (`.xlsx`), OpenPDF (`.pdf`), Springdoc OpenAPI (Swagger UI) |
| **Testing** | JUnit 5, Mockito, Spring MockMvc Integration Tests |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS v4, Recharts, `react-i18next`, Lucide Icons |
| **DevOps** | Docker, Docker Compose, Nginx, GitHub Actions CI |

---

## 🚀 Quick Start

### Option 1: Run with Docker Compose (Recommended)
```bash
docker compose up --build
```
- **Frontend UI:** http://localhost:3000
- **Backend API & Swagger:** http://localhost:8080/swagger-ui.html

### Option 2: Run Locally (Without Docker)
**Backend (H2 embedded PostgreSQL-mode + Flyway):**
```bash
cd backend
./mvnw spring-boot:run
```
**Frontend:**
```bash
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173**

---

## 🔑 Demo Accounts (Password: `Password123!`)

| Role | Email | Capabilities |
| :--- | :--- | :--- |
| **Employee** | `dev@kintaiflow.jp` | Check-in/out, submit leave/OT/corrections, export personal PDF |
| **Manager** | `manager@kintaiflow.jp` | All Employee features + Level-1 Department Approval |
| **HR Admin** | `hr@kintaiflow.jp` | Final Approval, Employee/Holiday CRUD, Monthly Closing, Excel Export |

---

## 🧪 Running Tests
```bash
cd backend
./mvnw test
```
Includes unit tests for the Japanese attendance/OT calculation engine, Mockito workflow state-machine tests, and end-to-end Spring Boot MockMvc integration tests.
