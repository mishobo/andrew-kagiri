-- Phase 9 (revised plan): activity log for profile/security auditing

create table activity_logs (
    id         bigserial primary key,
    school_id  bigint       not null references schools (id),
    user_id    bigint       not null references users (id),
    action     varchar(60)  not null,
    detail     varchar(255),
    created_at timestamp    not null default now()
);
create index idx_activity_logs_school on activity_logs (school_id);
create index idx_activity_logs_user on activity_logs (user_id);
