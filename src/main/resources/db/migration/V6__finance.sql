-- Phase 6: finance — settings, voteheads, fee structures, invoicing, collections,
-- capitation, promissory notes, income, expenses, suppliers

create table finance_settings (
    id              bigserial primary key,
    school_id       bigint      not null references schools (id) unique,
    receipt_format  varchar(10) not null default 'THERMAL',
    receipt_prefix  varchar(10) not null default 'RCT',
    next_receipt_no bigint      not null default 1,
    next_voucher_no bigint      not null default 1
);

create table bank_accounts (
    id         bigserial primary key,
    school_id  bigint       not null references schools (id),
    name       varchar(100) not null,
    bank       varchar(100) not null,
    account_no varchar(40)  not null,
    branch     varchar(100)
);
create index idx_bank_accounts_school on bank_accounts (school_id);

create table ledger_accounts (
    id        bigserial primary key,
    school_id bigint       not null references schools (id),
    code      varchar(10)  not null,
    name      varchar(120) not null,
    type      varchar(15)  not null,
    system    boolean      not null default false,
    unique (school_id, code)
);
create index idx_ledger_accounts_school on ledger_accounts (school_id);

create table fee_voteheads (
    id         bigserial primary key,
    school_id  bigint       not null references schools (id),
    name       varchar(100) not null,
    priority   int          not null default 1,
    applies_to varchar(15)  not null default 'ALL',
    active     boolean      not null default true,
    system     boolean      not null default false,
    unique (school_id, name)
);
create index idx_fee_voteheads_school on fee_voteheads (school_id);

create table fee_structures (
    id          bigserial primary key,
    school_id   bigint         not null references schools (id),
    class_id    bigint         not null references classes (id),
    term_id     bigint         not null references terms (id),
    votehead_id bigint         not null references fee_voteheads (id),
    amount      numeric(12, 2) not null,
    unique (class_id, term_id, votehead_id)
);
create index idx_fee_structures_school on fee_structures (school_id);

create table invoice_runs (
    id           bigserial primary key,
    school_id    bigint    not null references schools (id),
    class_id     bigint    not null references classes (id),
    term_id      bigint    not null references terms (id),
    generated_at timestamp not null default now(),
    unique (class_id, term_id)
);
create index idx_invoice_runs_school on invoice_runs (school_id);

create table student_invoice_items (
    id          bigserial primary key,
    school_id   bigint         not null references schools (id),
    student_id  bigint         not null references students (id),
    term_id     bigint         not null references terms (id),
    votehead_id bigint         not null references fee_voteheads (id),
    amount      numeric(12, 2) not null,
    source      varchar(15)    not null default 'STRUCTURE',
    created_at  timestamp      not null default now()
);
create index idx_invoice_items_school on student_invoice_items (school_id);
create index idx_invoice_items_student_term on student_invoice_items (student_id, term_id);

create table fee_payments (
    id              bigserial primary key,
    school_id       bigint         not null references schools (id),
    student_id      bigint         not null references students (id),
    term_id         bigint         not null references terms (id),
    receipt_no      varchar(30)    not null,
    amount          numeric(12, 2) not null,
    date            date           not null default current_date,
    mode            varchar(15)    not null default 'CASH',
    reference       varchar(60),
    bank_account_id bigint references bank_accounts (id),
    created_at      timestamp      not null default now(),
    unique (school_id, receipt_no)
);
create index idx_fee_payments_school on fee_payments (school_id);
create index idx_fee_payments_student_term on fee_payments (student_id, term_id);

create table gov_allocations (
    id             bigserial primary key,
    school_id      bigint         not null references schools (id),
    term_id        bigint         not null references terms (id),
    date           date           not null default current_date,
    amount         numeric(14, 2) not null,
    students_count int,
    remarks        varchar(255)
);
create index idx_gov_allocations_school on gov_allocations (school_id);

create table promissory_notes (
    id            bigserial primary key,
    school_id     bigint         not null references schools (id),
    student_id    bigint         not null references students (id),
    amount        numeric(12, 2) not null,
    promised_date date           not null,
    status        varchar(15)    not null default 'PENDING',
    remarks       varchar(255),
    created_at    timestamp      not null default now()
);
create index idx_promissory_notes_school on promissory_notes (school_id);

create table other_income (
    id                bigserial primary key,
    school_id         bigint         not null references schools (id),
    date              date           not null default current_date,
    source            varchar(150)   not null,
    ledger_account_id bigint references ledger_accounts (id),
    amount            numeric(12, 2) not null,
    mode              varchar(15)    not null default 'CASH',
    remarks           varchar(255)
);
create index idx_other_income_school on other_income (school_id);

create table expenses (
    id                bigserial primary key,
    school_id         bigint         not null references schools (id),
    date              date           not null default current_date,
    voucher_no        varchar(30)    not null,
    payee             varchar(150)   not null,
    ledger_account_id bigint references ledger_accounts (id),
    amount            numeric(12, 2) not null,
    mode              varchar(15)    not null default 'CASH',
    remarks           varchar(255),
    unique (school_id, voucher_no)
);
create index idx_expenses_school on expenses (school_id);

create table suppliers (
    id        bigserial primary key,
    school_id bigint       not null references schools (id),
    name      varchar(150) not null,
    phone     varchar(30),
    email     varchar(150),
    kra_pin   varchar(20),
    active    boolean      not null default true
);
create index idx_suppliers_school on suppliers (school_id);

create table supplier_invoices (
    id          bigserial primary key,
    school_id   bigint         not null references schools (id),
    supplier_id bigint         not null references suppliers (id),
    invoice_no  varchar(40)    not null,
    date        date           not null default current_date,
    amount      numeric(12, 2) not null,
    description varchar(255)
);
create index idx_supplier_invoices_school on supplier_invoices (school_id);

create table supplier_payments (
    id                  bigserial primary key,
    school_id           bigint         not null references schools (id),
    supplier_invoice_id bigint         not null references supplier_invoices (id),
    date                date           not null default current_date,
    amount              numeric(12, 2) not null,
    mode                varchar(15)    not null default 'BANK',
    reference           varchar(60)
);
create index idx_supplier_payments_school on supplier_payments (school_id);
