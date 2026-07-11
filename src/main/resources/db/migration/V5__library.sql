-- Phase 5: library — books, copies, circulation, stocktake, acquisitions

create table books (
    id           bigserial primary key,
    school_id    bigint       not null references schools (id),
    title        varchar(200) not null,
    author       varchar(150),
    isbn         varchar(30),
    category     varchar(30)  not null default 'TEXTBOOK',
    class_level  varchar(50),
    price        numeric(10, 2),
    created_at   timestamp    not null default now()
);
create index idx_books_school on books (school_id);

create table book_copies (
    id          bigserial primary key,
    school_id   bigint      not null references schools (id),
    book_id     bigint      not null references books (id) on delete cascade,
    copy_number varchar(30) not null,
    status      varchar(15) not null default 'AVAILABLE',
    unique (book_id, copy_number)
);
create index idx_book_copies_school on book_copies (school_id);
create index idx_book_copies_status on book_copies (book_id, status);

create table book_issues (
    id            bigserial primary key,
    school_id     bigint  not null references schools (id),
    copy_id       bigint  not null references book_copies (id),
    student_id    bigint  not null references students (id),
    issued_date   date    not null default current_date,
    due_date      date    not null,
    returned_date date,
    renewals      int     not null default 0,
    fine_amount   numeric(10, 2) not null default 0,
    fine_paid     boolean not null default false,
    remarks       varchar(255)
);
create index idx_book_issues_school on book_issues (school_id);
create index idx_book_issues_open on book_issues (school_id, returned_date);

create table stocktakes (
    id        bigserial primary key,
    school_id bigint    not null references schools (id),
    taken_on  date      not null default current_date,
    notes     varchar(255),
    created_at timestamp not null default now()
);
create index idx_stocktakes_school on stocktakes (school_id);

create table stocktake_items (
    id           bigserial primary key,
    school_id    bigint not null references schools (id),
    stocktake_id bigint not null references stocktakes (id) on delete cascade,
    book_id      bigint not null references books (id),
    expected     int    not null,
    counted      int    not null
);
create index idx_stocktake_items_school on stocktake_items (school_id);

create table acquisitions (
    id        bigserial primary key,
    school_id bigint not null references schools (id),
    book_id   bigint not null references books (id),
    quantity  int    not null,
    unit_cost numeric(10, 2),
    supplier  varchar(150),
    date      date   not null default current_date
);
create index idx_acquisitions_school on acquisitions (school_id);
