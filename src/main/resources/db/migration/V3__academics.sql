-- Phase 3: academics — subjects, exams, grade bands, mark settings, allocations, marks

create table subjects (
    id        bigserial primary key,
    school_id bigint      not null references schools (id),
    name      varchar(80) not null,
    code      varchar(20),
    unique (school_id, name)
);
create index idx_subjects_school on subjects (school_id);

create table exams (
    id         bigserial primary key,
    school_id  bigint       not null references schools (id),
    name       varchar(80)  not null,
    term_id    bigint       not null references terms (id),
    out_of     int          not null default 100,
    percentage numeric(5, 2) not null default 100,
    created_at timestamp    not null default now(),
    unique (school_id, name, term_id)
);
create index idx_exams_school on exams (school_id);

create table grade_bands (
    id        bigserial primary key,
    school_id bigint      not null references schools (id),
    grade     varchar(10) not null,
    min_score int         not null,
    max_score int         not null,
    remark    varchar(80),
    unique (school_id, grade)
);
create index idx_grade_bands_school on grade_bands (school_id);

create table mark_settings (
    id         bigserial primary key,
    school_id  bigint not null references schools (id),
    subject_id bigint not null references subjects (id),
    class_id   bigint not null references classes (id),
    stream_id  bigint references streams (id),
    exam_id    bigint not null references exams (id),
    out_of     int    not null,
    unique (subject_id, class_id, stream_id, exam_id)
);
create index idx_mark_settings_school on mark_settings (school_id);

create table subject_allocations (
    id         bigserial primary key,
    school_id  bigint not null references schools (id),
    student_id bigint not null references students (id),
    subject_id bigint not null references subjects (id),
    term_id    bigint not null references terms (id),
    unique (student_id, subject_id, term_id)
);
create index idx_subject_allocations_school on subject_allocations (school_id);

create table marks (
    id         bigserial primary key,
    school_id  bigint        not null references schools (id),
    student_id bigint        not null references students (id),
    subject_id bigint        not null references subjects (id),
    exam_id    bigint        not null references exams (id),
    score      numeric(6, 2) not null,
    updated_at timestamp     not null default now(),
    unique (student_id, subject_id, exam_id)
);
create index idx_marks_school on marks (school_id);
create index idx_marks_exam on marks (exam_id, subject_id);
