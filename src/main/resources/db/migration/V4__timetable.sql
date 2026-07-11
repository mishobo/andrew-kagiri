-- Phase 4: timetable — periods, rooms, lesson cards, constraints, versions, slots, substitutions

create table periods (
    id         bigserial primary key,
    school_id  bigint      not null references schools (id),
    label      varchar(40) not null,
    start_time time        not null,
    end_time   time        not null,
    type       varchar(10) not null default 'LESSON',
    position   int         not null default 0,
    days       varchar(40) not null default 'MON,TUE,WED,THU,FRI'
);
create index idx_periods_school on periods (school_id);

create table rooms (
    id        bigserial primary key,
    school_id bigint      not null references schools (id),
    name      varchar(60) not null,
    capacity  int,
    unique (school_id, name)
);
create index idx_rooms_school on rooms (school_id);

create table lesson_cards (
    id               bigserial primary key,
    school_id        bigint  not null references schools (id),
    teacher_id       bigint  not null references staff (id),
    subject_id       bigint  not null references subjects (id),
    class_id         bigint  not null references classes (id),
    stream_id        bigint references streams (id),
    term_id          bigint  not null references terms (id),
    periods_per_week int     not null default 4,
    allow_double     boolean not null default false,
    priority         varchar(10) not null default 'NORMAL',
    room_id          bigint references rooms (id)
);
create index idx_lesson_cards_school on lesson_cards (school_id);
create index idx_lesson_cards_term on lesson_cards (term_id);

create table teacher_constraints (
    id         bigserial primary key,
    school_id  bigint     not null references schools (id),
    teacher_id bigint     not null references staff (id),
    day        varchar(3) not null,
    period_id  bigint     not null references periods (id),
    unique (teacher_id, day, period_id)
);
create index idx_teacher_constraints_school on teacher_constraints (school_id);

create table subject_relationships (
    id           bigserial primary key,
    school_id    bigint      not null references schools (id),
    subject_a_id bigint      not null references subjects (id),
    subject_b_id bigint      not null references subjects (id),
    type         varchar(15) not null default 'MUST_NOT',
    unique (subject_a_id, subject_b_id, type)
);
create index idx_subject_relationships_school on subject_relationships (school_id);

create table timetable_versions (
    id           bigserial primary key,
    school_id    bigint       not null references schools (id),
    name         varchar(120) not null,
    term_id      bigint       not null references terms (id),
    status       varchar(15)  not null default 'DRAFT',
    score        numeric(5, 2),
    generated_at timestamp    not null default now()
);
create index idx_timetable_versions_school on timetable_versions (school_id);

create table timetable_slots (
    id             bigserial primary key,
    school_id      bigint     not null references schools (id),
    version_id     bigint     not null references timetable_versions (id) on delete cascade,
    lesson_card_id bigint     not null references lesson_cards (id) on delete cascade,
    day            varchar(3) not null,
    period_id      bigint     not null references periods (id),
    room_id        bigint references rooms (id),
    pinned         boolean    not null default false
);
create index idx_timetable_slots_version on timetable_slots (version_id);
create index idx_timetable_slots_school on timetable_slots (school_id);

create table substitutions (
    id                    bigserial primary key,
    school_id             bigint not null references schools (id),
    date                  date   not null,
    slot_id               bigint not null references timetable_slots (id) on delete cascade,
    substitute_teacher_id bigint not null references staff (id),
    remarks               varchar(255),
    unique (date, slot_id)
);
create index idx_substitutions_school on substitutions (school_id);
