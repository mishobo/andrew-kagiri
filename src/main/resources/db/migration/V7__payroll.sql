-- Phase 7: payroll — Kenya statutory rates (DB-stored), pay profiles, runs, payslips

create table payroll_settings (
    id                    bigserial primary key,
    school_id             bigint      not null references schools (id) unique,
    payslip_prefix        varchar(10) not null default 'PSL',
    kra_pin               varchar(20),
    nssf_employer_no      varchar(30),
    shif_employer_no      varchar(30),
    address               varchar(255),
    personal_relief       numeric(10, 2) not null default 2400,
    insurance_relief_rate numeric(5, 2)  not null default 15,
    insurance_relief_cap  numeric(10, 2) not null default 5000,
    auto_approve          boolean     not null default false
);

create table paye_bands (
    id         bigserial primary key,
    school_id  bigint         not null references schools (id),
    min_amount numeric(12, 2) not null,
    max_amount numeric(12, 2),
    rate       numeric(5, 2)  not null
);
create index idx_paye_bands_school on paye_bands (school_id);

create table nssf_settings (
    id          bigserial primary key,
    school_id   bigint        not null references schools (id) unique,
    rate        numeric(5, 2) not null default 6,
    lower_limit numeric(12, 2) not null default 8000,
    upper_limit numeric(12, 2) not null default 72000
);

create table shif_settings (
    id         bigserial primary key,
    school_id  bigint        not null references schools (id) unique,
    rate       numeric(5, 2) not null default 2.75,
    min_amount numeric(10, 2) not null default 300
);

create table housing_levy_settings (
    id            bigserial primary key,
    school_id     bigint        not null references schools (id) unique,
    employee_rate numeric(5, 2) not null default 1.5,
    employer_rate numeric(5, 2) not null default 1.5
);

create table pension_settings (
    id             bigserial primary key,
    school_id      bigint        not null references schools (id) unique,
    default_rate   numeric(5, 2) not null default 0,
    max_deductible numeric(12, 2) not null default 30000,
    fund_name      varchar(120)
);

create table allowance_types (
    id        bigserial primary key,
    school_id bigint       not null references schools (id),
    name      varchar(100) not null,
    taxable   boolean      not null default true,
    unique (school_id, name)
);
create index idx_allowance_types_school on allowance_types (school_id);

create table deduction_types (
    id        bigserial primary key,
    school_id bigint       not null references schools (id),
    name      varchar(100) not null,
    unique (school_id, name)
);
create index idx_deduction_types_school on deduction_types (school_id);

create table staff_pay_profiles (
    id                bigserial primary key,
    school_id         bigint         not null references schools (id),
    staff_id          bigint         not null references staff (id) unique,
    basic_salary      numeric(12, 2) not null default 0,
    kra_pin           varchar(20),
    nssf_no           varchar(30),
    shif_no           varchar(30),
    bank_name         varchar(100),
    bank_account      varchar(40),
    pension_rate      numeric(5, 2)  not null default 0,
    insurance_premium numeric(12, 2) not null default 0
);
create index idx_staff_pay_profiles_school on staff_pay_profiles (school_id);

create table staff_allowances (
    id                bigserial primary key,
    school_id         bigint         not null references schools (id),
    staff_id          bigint         not null references staff (id),
    allowance_type_id bigint         not null references allowance_types (id),
    amount            numeric(12, 2) not null,
    unique (staff_id, allowance_type_id)
);
create index idx_staff_allowances_school on staff_allowances (school_id);

create table staff_deductions (
    id                bigserial primary key,
    school_id         bigint         not null references schools (id),
    staff_id          bigint         not null references staff (id),
    deduction_type_id bigint         not null references deduction_types (id),
    amount            numeric(12, 2) not null,
    unique (staff_id, deduction_type_id)
);
create index idx_staff_deductions_school on staff_deductions (school_id);

create table payroll_runs (
    id         bigserial primary key,
    school_id  bigint      not null references schools (id),
    month      int         not null,
    year       int         not null,
    status     varchar(15) not null default 'DRAFT',
    created_at timestamp   not null default now(),
    unique (school_id, month, year)
);
create index idx_payroll_runs_school on payroll_runs (school_id);

create table payslips (
    id               bigserial primary key,
    school_id        bigint         not null references schools (id),
    run_id           bigint         not null references payroll_runs (id) on delete cascade,
    staff_id         bigint         not null references staff (id),
    payslip_no       varchar(30)    not null,
    basic            numeric(12, 2) not null,
    allowances       numeric(12, 2) not null default 0,
    gross            numeric(12, 2) not null,
    nssf             numeric(12, 2) not null default 0,
    shif             numeric(12, 2) not null default 0,
    housing_levy     numeric(12, 2) not null default 0,
    pension          numeric(12, 2) not null default 0,
    taxable_pay      numeric(12, 2) not null default 0,
    paye             numeric(12, 2) not null default 0,
    other_deductions numeric(12, 2) not null default 0,
    net              numeric(12, 2) not null,
    unique (run_id, staff_id)
);
create index idx_payslips_school on payslips (school_id);
create index idx_payslips_staff on payslips (staff_id);
