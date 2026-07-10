-- Phase 2: students, staff, attendance

create table students (
    id              bigserial primary key,
    school_id       bigint       not null references schools (id),
    adm_no          varchar(30)  not null,
    name            varchar(150) not null,
    gender          varchar(10)  not null,
    date_of_birth   date,
    class_id        bigint       not null references classes (id),
    stream_id       bigint references streams (id),
    category        varchar(15)  not null default 'DAY',
    guardian_name   varchar(150),
    guardian_phone  varchar(30),
    upi_no          varchar(30),
    photo_path      varchar(255),
    admission_date  date         not null default current_date,
    status          varchar(15)  not null default 'ACTIVE',
    exit_date       date,
    exit_remarks    varchar(255),
    created_at      timestamp    not null default now(),
    unique (school_id, adm_no)
);
create index idx_students_school on students (school_id);
create index idx_students_class on students (class_id);
create index idx_students_status on students (school_id, status);

create table staff (
    id              bigserial primary key,
    school_id       bigint       not null references schools (id),
    id_passport     varchar(30)  not null,
    name            varchar(150) not null,
    gender          varchar(10)  not null,
    staff_role      varchar(60)  not null default 'Teacher',
    employment_type varchar(15)  not null default 'TEACHING',
    phone           varchar(30),
    email           varchar(150),
    tsc_no          varchar(30),
    hire_date       date,
    status          varchar(15)  not null default 'ACTIVE',
    exit_date       date,
    exit_remarks    varchar(255),
    created_at      timestamp    not null default now(),
    unique (school_id, id_passport)
);
create index idx_staff_school on staff (school_id);
create index idx_staff_status on staff (school_id, status);

create table student_attendance (
    id         bigserial primary key,
    school_id  bigint      not null references schools (id),
    student_id bigint      not null references students (id),
    date       date        not null,
    status     varchar(10) not null,
    remarks    varchar(255),
    unique (student_id, date)
);
create index idx_student_attendance_school_date on student_attendance (school_id, date);

create table staff_attendance (
    id        bigserial primary key,
    school_id bigint      not null references schools (id),
    staff_id  bigint      not null references staff (id),
    date      date        not null,
    status    varchar(10) not null,
    remarks   varchar(255),
    unique (staff_id, date)
);
create index idx_staff_attendance_school_date on staff_attendance (school_id, date);
