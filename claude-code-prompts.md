### initial project build
Build a multi-tenant SaaS School Management System for Kenyan schools, modelled after Elimikasa (elimikasa.co.ke). Use the detailed specification 
  ▎ in project-plan.md as the source of truth for scope, and the reference UI screenshots under screenshots/ (organized by module: students, staff, 
  ▎ academics, timetable, finance, payroll, communication, profile) as the visual guide for layouts.
  ▎
  ▎ Tech stack (non-negotiable):
  ▎ - Java 21 + Spring Boot 3.x (Maven), Spring MVC + Spring Security (form login, session-based) + Spring Data JPA/Hibernate
  ▎ - PostgreSQL with Flyway migrations
  ▎ - Thymeleaf server-rendered templates styled with Tailwind CSS, Alpine.js for client interactivity (modals, tabs, dropdowns, collapsible sidebar)
  ▎ - OpenHTMLToPDF for PDF generation (payslips, receipts), Apache Commons CSV for exports
  ▎
  ▎ Multi-tenancy: Every school is a tenant identified by a unique school code. All domain tables carry school_id; implement a SchoolTenantFilter +
  ▎ TenantContext ThreadLocal so every repository query is automatically scoped to the current school — no cross-tenant leakage. Roles: school_admin,
  ▎ teacher, accountant, librarian, parent, enforced with @PreAuthorize and sec:authorize in templates.
  ▎
  ▎ Build in this order, committing after each phase and keeping the app runnable at all times:
  ▎ 1. Foundation — project scaffold, Flyway baseline (schools, users, roles, academic years, terms, classes, streams), login, tenant filter, school 
  ▎ onboarding, base Thymeleaf layout (collapsible sidebar, header with school name/code badge, SMS balance, notification bell, user menu)
  ▎ 2. Students & Staff — records with stats headers (gender/category/class breakdowns), filters, admit/transfer/alumni flows, ID cards, attendance 
  ▎ sheets and reports
  ▎ 3. Academics — exam settings, subject allocation, set/record/edit marks, marks status, exam analysis, spreadsheet view
  ▎ 4. Timetable (hardest module) — period setup with presets, lesson cards, constraints, an auto-generator (constraint solver — backtracking or 
  ▎ simulated annealing) producing scored versions, partial regeneration with pinning, views by class/teacher/master/workload/room/quality, 
  ▎ drag-and-drop editing, substitutions
  ▎ 5. Library — books inventory, circulation (issue/return/renew, fines), reports, stocktake
  ▎ 6. Finance — voteheads, fee structures per class/term/year, invoicing, government capitation, fee collection with dual-format receipts (58mm 
  ▎ thermal + A4 Epson LX-350 continuous), expenses, supplier payments, ledger accounts, close-term balance carry-forward (with preview, irreversible),
  ▎ full payment and accounting reports
  ▎ 7. Payroll — Kenya statutory compliance: PAYE bands, NSSF, SHIF, Housing Levy, pension cap (KES 30,000/month), personal relief (KES 2,400/month), 
  ▎ insurance relief — all rates stored in DB tables, not hardcoded. 4-step payslip generation wizard, PDF payslips, Master Payroll / P9 / SHIF / 
  ▎ Housing Levy / Bank Schedule reports
  ▎ 8. Inventory — suppliers, purchase orders, invoices, GRN, stock levels with low-stock alerts
  ▎ 9. Transport — routes with KES one-way/two-way fares, vehicles, student-route assignments
  ▎ 10. Communication — SMS via Airtouch/LEMBUR HTTP API (per-school credentials, live credit balance in header), SMS/email compose with class/group 
  ▎ 1. Foundation — project scaffold, Flyway baseline (schools, users, roles, academic years, terms, classes, streams), login, tenant filter, school
  ▎ onboarding, base Thymeleaf layout (collapsible sidebar, header with school name/code badge, SMS balance, notification bell, user menu)
  ▎ 2. Students & Staff — records with stats headers (gender/category/class breakdowns), filters, admit/transfer/alumni flows, ID cards, attendance
  ▎ sheets and reports
  ▎ 3. Academics — exam settings, subject allocation, set/record/edit marks, marks status, exam analysis, spreadsheet view
  ▎ 4. Timetable (hardest module) — period setup with presets, lesson cards, constraints, an auto-generator (constraint solver — backtracking or
  ▎ simulated annealing) producing scored versions, partial regeneration with pinning, views by class/teacher/master/workload/room/quality,
  ▎ drag-and-drop editing, substitutions
  ▎ 5. Library — books inventory, circulation (issue/return/renew, fines), reports, stocktake
  ▎ 6. Finance — voteheads, fee structures per class/term/year, invoicing, government capitation, fee collection with dual-format receipts (58mm
  ▎ thermal + A4 Epson LX-350 continuous), expenses, supplier payments, ledger accounts, close-term balance carry-forward (with preview, irreversible),
  ▎ full payment and accounting reports
  ▎ 7. Payroll — Kenya statutory compliance: PAYE bands, NSSF, SHIF, Housing Levy, pension cap (KES 30,000/month), personal relief (KES 2,400/month),
  ▎ insurance relief — all rates stored in DB tables, not hardcoded. 4-step payslip generation wizard, PDF payslips, Master Payroll / P9 / SHIF /
  ▎ Housing Levy / Bank Schedule reports
  ▎ 8. Inventory — suppliers, purchase orders, invoices, GRN, stock levels with low-stock alerts
  ▎ 9. Transport — routes with KES one-way/two-way fares, vehicles, student-route assignments
  ▎ 10. Communication — SMS via Airtouch/LEMBUR HTTP API (per-school credentials, live credit balance in header), SMS/email compose with class/group
  ▎ filters, history logs
  ▎ 11. Settings & polish — system settings, user management, profile, notifications, and PDF/CSV export endpoints (/export?format=csv|pdf) on every
  ▎ list view
  ▎
  ▎ Conventions: Follow the package structure in project-plan.md (domain/, repository/, service/, web/, dto/ per module). Terms are the primary
  ▎ billing/academic cycle — fees, marks, timetables, and payroll are all term-scoped. Currency is KES throughout. Seed a demo school with realistic
  ▎ Kenyan data (classes PP1–Grade 9, streams, ~200 students, ~20 staff) so every screen renders with data. Write unit tests for KenyaPayrollService 
  ▎ and TimetableGenerator at minimum, plus MockMvc tests for auth and tenant isolation.
  ▎
  ▎ Start with Phase 1 and verify the app boots and login works before moving on. Ask me before making decisions that deviate from project-plan.md.