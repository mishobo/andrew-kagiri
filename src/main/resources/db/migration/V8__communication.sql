-- Phase 8 (revised plan): communication — SMS settings, SMS/email logs

create table sms_settings (
    id                 bigserial primary key,
    school_id          bigint       not null references schools (id) unique,
    provider           varchar(40)  not null default 'LEMBUR (Airtouch)',
    sender_id          varchar(20),
    api_url            varchar(255),
    api_key            varchar(255),
    password           varchar(255),
    balance_cache      int          not null default 0,
    balance_checked_at timestamp
);

create table sms_logs (
    id               bigserial primary key,
    school_id        bigint      not null references schools (id),
    created_at       timestamp   not null default now(),
    audience         varchar(120),
    recipients_count int         not null default 0,
    message          text        not null,
    status           varchar(15) not null default 'SENT',
    error            varchar(255),
    sent_by          varchar(150)
);
create index idx_sms_logs_school on sms_logs (school_id);

create table email_logs (
    id               bigserial primary key,
    school_id        bigint       not null references schools (id),
    created_at       timestamp    not null default now(),
    audience         varchar(120),
    recipients_count int          not null default 0,
    subject          varchar(200) not null,
    body             text         not null,
    status           varchar(15)  not null default 'SENT',
    error            varchar(255),
    sent_by          varchar(150)
);
create index idx_email_logs_school on email_logs (school_id);
