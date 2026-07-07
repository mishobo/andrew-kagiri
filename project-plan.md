# School Management System — Project Plan

## Overview

A multi-tenant SaaS School Management System for Kenyan schools, modelled after Elimikasa (elimikasa.co.ke). Each school is an isolated tenant identified by a unique school code. The system covers student/staff records, academics, timetabling, library, finance, payroll, inventory, transport, and communication.

**Target market:** Kenyan primary and secondary schools  
**Currency:** KES (Kenya Shillings)  
**Statutory context:** KRA PAYE, NSSF, SHIF, Housing Levy, Pension (Kenya-specific)  
**SMS provider:** Airtouch / LEMBUR (Africa-focused bulk SMS)

---

## Tech Stack

| Layer | Choice | Reason |
|---|---|---|
| Language | Java 21 | LTS release; virtual threads (Project Loom) available |
| Framework | Spring Boot 3.x | Production-ready; Spring MVC + Spring Security + Spring Data JPA |
| Build tool | Maven | Standard Spring Boot dependency management |
| Template engine | Thymeleaf | Server-rendered HTML; integrates natively with Spring MVC |
| Styling | Tailwind CSS (CDN or build step) + Alpine.js | Utility-first CSS; Alpine for lightweight JS interactivity (modals, dropdowns, tabs) |
| ORM | Spring Data JPA + Hibernate | Standard Java persistence; schema migrations via Flyway |
| Database | PostgreSQL | Multi-tenant row-level data isolation |
| Auth | Spring Security (form login, session-based) | Role-based access; per-tenant session scoping |
| File storage | AWS S3 / Cloudflare R2 (via AWS SDK) | Receipts, ID card photos, payslip PDFs |
| SMS | Airtouch / LEMBUR HTTP API (RestTemplate / WebClient) | Kenya/Africa SMS delivery |
| Email | Spring Mail (JavaMailSender) + SMTP | Transactional email |
| PDF generation | iText 7 or Flying Saucer (OpenHTMLToPDF) | Payslips, receipts — render Thymeleaf template to PDF |
| CSV export | Apache Commons CSV or OpenCSV | All list views export to CSV |
| Deployment | Railway / Render / VPS (Docker) + managed PostgreSQL | Java-friendly hosting |

---

## Multi-Tenancy Model

- Each school is a `School` record with a unique `code` (e.g. "350")
- All major tables have a `school_id` foreign key — no cross-tenant data leakage
- Users belong to a school and carry a role: `school_admin`, `teacher`, `accountant`, `librarian`, `parent`
- School-level settings (name, logo, SMS config, payroll config) stored in a `school_settings` table

---

## Module Breakdown & Implementation Phases

### Phase 1 — Foundation (Weeks 1–3)

**Goal:** Runnable app with auth, tenant setup, and core data models.

- [ ] Spring Boot project scaffold: `spring-boot-starter-web`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `flyway-core`, `postgresql` driver
- [ ] Flyway baseline migration: `schools`, `users`, `roles`, `academic_years`, `terms`, `classes`, `streams`
- [ ] Spring Security form login with session-based auth; `SchoolTenantFilter` injects current school into request context
- [ ] `@TenantScoped` convention — all JPA repositories include `school_id` in every query via a base `BaseEntity` with `schoolId`
- [ ] School onboarding controller: create school, set school code, upload logo
- [ ] Thymeleaf layout fragment (`layout/base.html`): collapsible sidebar, global header (school name, code badge, SMS balance, notification bell, user menu)
- [ ] Role-based method security (`@PreAuthorize`) and Thymeleaf `sec:authorize` for menu visibility

---

### Phase 2 — Students & Staff (Weeks 4–6)

**Students Manager**
- Student records: ADM number, name, gender, class, stream, category (Day/Boarding), guardian, phone
- Stats header: total, male/female split, boarding/day split, by-class breakdown
- Filters: class, gender, category; search by name/ADM
- Actions: admit pupil, transfer, alumni, ID cards, student clearance
- Sub-pages: Students List, Transferred List, Class List, Alumni List
- Attendance Sheet & Attendance Report

**Staff Manager**
- Staff records: employee number, name, gender, role (Teaching/Non-Teaching), system role, phone, email
- Stats: total, male/female, teaching/non-teaching, by role
- Sub-pages: Staff List, Former Staff, Attendance Sheet, Attendance Report

---

### Phase 3 — Academics (Weeks 7–9)

**Academic Manager**

- **Dean Settings** — school-wide academic configuration
- **Exam Settings** — define exams (name, term, year, out-of value, percentage weight)
- **Subject Allocation** — assign which subjects a student takes per class/term (handles optional subjects)
- **Set Marks** — configure max marks per subject/class/stream/year/term/exam
- **Record Marks** — enter marks for each student per subject/exam
- **Edit Marks** — correct previously entered marks
- **Marks Status** — overview of which marks have been entered vs. pending
- **Exam Analysis** — per-student and per-class analysis
- **Spreadsheet** — bulk marks view/export

---

### Phase 4 — Timetable (Weeks 10–12)

**Timetable** *(most complex module)*

- **Period Setup** — define school day: periods, start/end times, break slots, days active; presets: 7-period, 8-period (with ACTE standards), or custom
- **Lesson Cards** — define which teacher teaches which subject to which class, how many periods/week, whether double lessons are allowed, priority
- **Constraints** — teacher unavailability, room constraints
- **Generate** — automatic timetable generator that places lesson cards into period slots; produces a scored version (e.g. 96.88%); save named versions per term
- **Partial Regeneration** — regenerate selected classes while keeping others pinned
- **View Timetable** — tabs: By Class, By Teacher, Master View, Workload, By Room, Quality
  - Workload shows utilisation % per teacher; flags lightest/busiest teachers
  - Quality tab shows conflicts: teacher day-compactness, consecutive lesson limits, etc.
- **Edit Timetable** — drag lessons between slots; right-click to pin/remove; auto-save
- **Relationships** — pair subjects that must/must not be taught simultaneously
- **Substitutions** — cover absent teachers

---

### Phase 5 — Library (Week 13)

- **Dashboard** — total books, available, issued, overdue, reservations, outstanding fines
- **Books Inventory** — add/edit books (title, author, ISBN, type, form, copies); bulk import
- **Book Circulation** — issue book to student, return, renew; overdue tracking; fines management
- **Reports** — Accession Register, Circulation, Overdue, Borrowing, By Category
- **Stocktake** — periodic physical count reconciliation
- **Acquisitions** — record new book purchases

---

### Phase 6 — Finance (Weeks 14–17)

**Finance Settings**
- Bank Accounts — add school bank accounts
- Ledger Accounts — chart of accounts aligned to IFRS/IAS; Kenya-specific statutory accounts; template library
- Receipt Settings — thermal printer format or Epson LX-350 (A4 continuous feed)

**Fees / Invoicing**
- **Voteheads** — fee line items (Admission Fee, Tuition, Transport, Book Fund, Stationery, etc.); priority ordering; applies-to scope
- **Gov. Allocation** — government capitation amounts per student
- **Set Fees & Invoice** — set fee amounts by class/term/year per votehead; generate invoices; status: Not Invoiced / Invoiced
- **Recurring Fees** — carry forward fee amounts from one term to the next (preserves per-student adjustments)
- **Invoice per Student** — view/print individual student invoice
- **Fees Adjustment** — adjust fee amounts for individual students
- **Close Term** — writes balance B/F to next term (irreversible; preview balances before confirming)

**Collections & Payments**
- **Collect Fees** — record fee payments; generate receipts (thermal/A4)
- **Gov. Allocations** — record capitation receipts
- **Promissory Notes** — record and track promised payments
- **Collect Income** — non-fee income (rentals, events, donations); ledger posting
- **Expenses** — record school expenses/disbursements; voucher numbers; payee; ledger allocation
- **Pay Suppliers** — track supplier invoices and payments; outstanding balances

**Reports**
- Payment Reports: Receipts Analysis, Fees Balances, Balances As At Date, Fees Summary, Fees Arrears, Votehead Analysis
- Accounting Reports: Income & Expenditure statement, Monthly Cash Flow

---

### Phase 7 — Payroll (Weeks 18–20)

**Kenya statutory compliance required.**

**Payroll Settings**
- General: payslip prefix, currency (KES), org name, KRA PIN, NSSF employer no., SHIF employer no., organisation address
- PAYE Tax Brackets (per current KRA bands)
- NSSF rates
- SHIF rates
- Housing Levy rates
- Pension: default rate %, max allowable deduction (KES 30,000/month per KRA), pension fund name

**Core Payroll**
- Allowances — define allowance types (taxable/non-taxable)
- Deductions — define deduction types
- Reliefs — PAYE reliefs: Personal Relief (KES 2,400/month), Insurance Relief (15% of premiums, max KES 5,000/month)
- **Generate Payslips** — 4-step wizard: Select Period → Select Staff (all or specific) → Review & Preview (gross, deductions, net per employee) → Confirm; auto-approve option
- **Payslips** — browse and download individual payslips (PDF)

**Reports**
- Master Payroll (gross, allowances, NSSF, NHIF/SHIF, PAYE, net)
- P9 (annual PAYE return per employee)
- NHIF / SHIF schedule
- Housing Levy schedule
- Bank Schedule (for bank transfer file)

---

### Phase 8 — Inventory (Week 21)

- **Dashboard** — active suppliers, open POs, pending invoices, low stock alerts, stock value, total items
- **Settings** — warehouse/department configuration
- **Suppliers** — supplier records
- **Purchase Orders** — create and track POs
- **Invoices** — record and match supplier invoices to POs
- **Receive Items (GRN)** — goods received notes
- **Stock** — current stock levels, stock items

---

### Phase 9 — Transport (Week 22)

- **Routes** — route name, stops, vehicle assignment, driver, one-way/two-way pricing (KES)
- **Student Routes** — assign students to routes
- **Vehicles** — registration, type, year, capacity, driver, assigned route
- **Reports** — students per route, transport fee reconciliation

---

### Phase 10 — Communication (Week 23)

- **SMS Settings** — SMS provider config (LEMBUR/Airtouch): provider, sender ID, API URL, API key; live SMS credit balance display
- **Send SMS** — compose and send SMS to students/parents/staff; filter by class, group
- **SMS History** — sent messages log
- **Send Email** — compose and send email
- **Email History** — sent emails log

---

### Phase 11 — System Settings & Polish (Week 24)

- System Settings — school profile, academic year/term management, user management, permissions
- My Profile — personal info, security (password change), activity log
- Notifications — in-app notification bell (SMS balance alerts, etc.)
- Pocket Money module (student tuck-shop/pocket money management)
- Online Classes module
- Print / PDF / CSV export on all list views
- Responsive layout audit

---

## Database Schema (Core Tables)

```
schools               — tenant root
users                 — school_id, role, name, email, phone
academic_years        — school_id, year
terms                 — school_id, academic_year_id, term_number, start_date, end_date
classes               — school_id, name (GRADE 1 … PP2 etc.)
streams               — class_id, name (BLUE, YELLOW, JS etc.)
students              — school_id, adm_no, name, gender, class_id, stream_id, category
staff                 — school_id, emp_no, name, gender, role_type, system_role
subjects              — school_id, name, code
subject_allocations   — student_id, subject_id, class_id, term_id
exams                 — school_id, name, term_id, out_of, percentage
marks                 — student_id, exam_id, subject_id, score
periods               — school_id, name, start_time, end_time, type (lesson/break), days
lesson_cards          — school_id, teacher_id (staff), subject_id, class_id, periods_per_week
timetable_versions    — school_id, name, term_id, status (draft/published), score
timetable_slots       — version_id, period_id, day, lesson_card_id, room, pinned
books                 — school_id, title, author, isbn, type, copies_total
book_copies           — book_id, copy_number, status
book_issues           — copy_id, student_id, issued_date, due_date, returned_date, fine
fee_voteheads         — school_id, name, priority, applies_to
fee_structures        — school_id, class_id, term_id, year, votehead_id, amount
student_invoices      — student_id, term_id, year, votehead_id, amount, adjustment
fee_payments          — student_id, term_id, receipt_no, amount, date, mode, ledger_id
payroll_runs          — school_id, month, year, status, gross, paye, net
payslips              — run_id, staff_id, basic, allowances, deductions, paye, nssf, shif, housing_levy, net
transport_routes      — school_id, name, one_way_fare, two_way_fare
vehicles              — school_id, reg_no, type, year, capacity, driver_id
student_routes        — student_id, route_id, term_id
```

---

## Key Design Decisions

1. **Multi-tenancy via `school_id`** — every query scoped to current tenant; use a `TenantContext` ThreadLocal populated by `SchoolTenantFilter`; all JPA repositories extend a `TenantAwareRepository` that enforces `school_id` on every query
2. **Terms are the primary billing cycle** — fees, marks, timetables, and payroll are all term-scoped; a `TermContext` helper resolves the active term per request
3. **Thymeleaf + Alpine.js** — Thymeleaf handles full-page renders and form submissions; Alpine.js (`x-data`, `x-show`, `x-on`) handles client-side interactivity (tabs, modals, collapsible sidebar, live search) without a heavy JS framework
4. **Timetable is the hardest module** — auto-generation needs a constraint-solver (backtracking or simulated annealing); encapsulate in `TimetableGenerator` service with a clearly defined `TimetableRequest` / `TimetableResult` contract; build manual drag-and-drop editing first
5. **Kenya payroll must be exact** — PAYE bands, NSSF tiers, SHIF rates, Housing Levy rates, and relief caps are stored in DB tables (not hardcoded) so they can be updated when KRA issues new circulars; `KenyaPayrollService` reads current rates at run time
6. **Receipts need dual format** — thermal (58mm, ESC/POS-friendly layout) and A4 (Epson LX-350 continuous feed); implement as two separate Thymeleaf PDF templates rendered via OpenHTMLToPDF
7. **SMS credits are per-school** — each school has its own Airtouch/LEMBUR credentials in `sms_settings`; credit balance is fetched from the provider API and cached per session; displayed in the global header
8. **PDF / CSV on every list view** — controllers expose `/export?format=csv` and `/export?format=pdf` endpoints; reuse the same service-layer query with a different view renderer

---

## Project Structure (Spring Boot / Maven)

```
src/
  main/
    java/com/school/
      SchoolApplication.java
      config/
        SecurityConfig.java         — Spring Security form login, role hierarchy
        TenantConfig.java           — SchoolTenantFilter, TenantContext ThreadLocal
        WebMvcConfig.java           — Thymeleaf extras, static resources
      domain/                       — JPA entities (one package per module)
        core/      School, User, Role, AcademicYear, Term, Class, Stream
        student/   Student, Attendance, ...
        staff/     Staff, ...
        academic/  Exam, Subject, Mark, SubjectAllocation, ...
        timetable/ Period, LessonCard, TimetableVersion, TimetableSlot, ...
        library/   Book, BookCopy, BookIssue, ...
        finance/   Votehead, FeeStructure, FeePayment, Expense, LedgerAccount, ...
        payroll/   PayrollRun, Payslip, Allowance, Deduction, PayeRate, ...
        inventory/ Supplier, PurchaseOrder, StockItem, ...
        transport/ Route, Vehicle, StudentRoute, ...
        comms/     SmsLog, EmailLog, SmsSettings, ...
      repository/                   — Spring Data JPA repositories (per module)
      service/                      — Business logic (per module)
        payroll/KenyaPayrollService.java   — PAYE, NSSF, SHIF, Housing Levy engine
        timetable/TimetableGenerator.java  — constraint-solver
        finance/ReceiptService.java        — thermal + A4 PDF receipts
        comms/SmsService.java              — Airtouch/LEMBUR HTTP client
      web/                          — Spring MVC controllers (per module)
        AuthController.java
        DashboardController.java
        students/StudentController.java
        staff/StaffController.java
        academics/ExamController.java, MarksController.java, ...
        timetable/TimetableController.java
        library/LibraryController.java
        finance/FeesController.java, PaymentsController.java, ...
        payroll/PayrollController.java
        inventory/InventoryController.java
        transport/TransportController.java
        comms/CommunicationController.java
        settings/SystemSettingsController.java
      dto/                          — Request/response DTOs (per module)
      util/
        PdfGenerator.java           — iText / OpenHTMLToPDF wrapper
        CsvExporter.java            — Apache Commons CSV wrapper
        DateUtils.java

    resources/
      templates/
        layout/
          base.html                 — Thymeleaf layout: sidebar + header
          fragments/sidebar.html
          fragments/header.html
        auth/login.html
        dashboard/index.html
        students/list.html, form.html, ...
        staff/list.html, ...
        academics/exams.html, marks.html, ...
        timetable/setup.html, view.html, edit.html, ...
        library/dashboard.html, inventory.html, ...
        finance/fees.html, payments.html, reports.html, ...
        payroll/dashboard.html, generate.html, payslip.html, ...
        inventory/dashboard.html, ...
        transport/routes.html, vehicles.html, ...
        comms/sms.html, email.html, ...
        settings/index.html
        profile/index.html
      static/
        css/
          app.css                   — Tailwind output
        js/
          alpine.min.js             — Alpine.js for UI interactivity
          app.js
      db/migration/                 — Flyway SQL migrations (V1__init.sql, V2__students.sql, ...)
      application.yml
      application-dev.yml
      application-prod.yml

  test/
    java/com/school/
      service/                      — Unit tests for business logic
      web/                          — MockMvc integration tests
```

---

## Out of Scope (for now)

- Mobile app (parent portal)
- Online class video streaming
- Exam paper generation / CBT (computer-based testing)
- Government reporting integration (NEMIS, TSC)
