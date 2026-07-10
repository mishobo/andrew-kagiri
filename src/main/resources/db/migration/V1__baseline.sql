-- Phase 1 baseline: tenancy root, auth, academic calendar, classes/streams

create table schools (
    id         bigserial primary key,
    code       varchar(20)  not null unique,
    name       varchar(150) not null,
    address    varchar(255),
    county     varchar(80),
    phone      varchar(30),
    email      varchar(150),
    logo_path  varchar(255),
    motto      varchar(255),
    active     boolean      not null default true,
    created_at timestamp    not null default now()
);

create table roles (
    id   bigserial primary key,
    name varchar(40) not null unique
);

insert into roles (name) values
    ('SCHOOL_ADMIN'), ('TEACHER'), ('ACCOUNTANT'), ('LIBRARIAN'), ('PARENT');

create table users (
    id            bigserial primary key,
    school_id     bigint       not null references schools (id),
    role_id       bigint       not null references roles (id),
    name          varchar(150) not null,
    email         varchar(150) not null unique,
    phone         varchar(30),
    password_hash varchar(100) not null,
    active        boolean      not null default true,
    created_at    timestamp    not null default now()
);
create index idx_users_school on users (school_id);

create table academic_years (
    id         bigserial primary key,
    school_id  bigint  not null references schools (id),
    year       int     not null,
    is_current boolean not null default false,
    unique (school_id, year)
);
create index idx_academic_years_school on academic_years (school_id);

create table terms (
    id               bigserial primary key,
    school_id        bigint      not null references schools (id),
    academic_year_id bigint      not null references academic_years (id),
    term_number      int         not null,
    name             varchar(30) not null,
    start_date       date        not null,
    end_date         date        not null,
    is_current       boolean     not null default false,
    closed           boolean     not null default false,
    unique (academic_year_id, term_number)
);
create index idx_terms_school on terms (school_id);

create table classes (
    id          bigserial primary key,
    school_id   bigint      not null references schools (id),
    name        varchar(50) not null,
    level_order int         not null default 0,
    unique (school_id, name)
);
create index idx_classes_school on classes (school_id);

create table streams (
    id        bigserial primary key,
    school_id bigint      not null references schools (id),
    class_id  bigint      not null references classes (id),
    name      varchar(50) not null,
    unique (class_id, name)
);
create index idx_streams_school on streams (school_id);
