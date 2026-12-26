create table students (
    id             uuid primary key,
    matricule      varchar(32)  not null unique,
    first_name     varchar(100) not null,
    last_name      varchar(100) not null,
    email          varchar(190) not null unique,
    program        varchar(100),
    specialty      varchar(100),
    academic_year  varchar(20),
    registered_at  timestamp(6) with time zone,
    created_at     timestamp(6) with time zone not null,
    updated_at     timestamp(6) with time zone not null
);

create index ix_students_filters on students (program, specialty, academic_year);
create index ix_students_last_name on students (lower(last_name));

create table user_accounts (
    id                     uuid primary key,
    email                  varchar(190) not null unique,
    password_hash          varchar(100) not null,
    role                   varchar(20)  not null check (role in ('STUDENT', 'REVIEWER', 'ADMIN', 'SUPER_ADMIN')),
    status                 varchar(30)  not null check (status in ('PENDING_VERIFICATION', 'ACTIVE', 'DISABLED')),
    student_id             uuid unique references students (id),
    failed_login_attempts  integer not null default 0,
    locked_until           timestamp(6) with time zone,
    email_verified_at      timestamp(6) with time zone,
    last_login_at          timestamp(6) with time zone,
    created_at             timestamp(6) with time zone not null,
    updated_at             timestamp(6) with time zone not null,
    constraint ck_student_role_has_student check (role <> 'STUDENT' or student_id is not null)
);

create table verification_codes (
    id           uuid primary key,
    user_id      uuid not null references user_accounts (id) on delete cascade,
    purpose      varchar(30)  not null,
    code_hash    varchar(100) not null,
    expires_at   timestamp(6) with time zone not null,
    attempts     integer not null default 0,
    consumed_at  timestamp(6) with time zone,
    created_at   timestamp(6) with time zone not null,
    updated_at   timestamp(6) with time zone not null
);

create index ix_verification_codes_user on verification_codes (user_id, purpose, created_at desc);

create table dossiers (
    id                    uuid primary key,
    student_id            uuid not null references students (id),
    dossier_type          varchar(20)  not null check (dossier_type in ('CERTIFICATION', 'INTERNSHIP')),
    status                varchar(20)  not null
        check (status in ('DRAFT', 'SUBMITTED', 'IN_REVIEW', 'NEEDS_COMPLETION', 'APPROVED', 'REJECTED')),
    title                 varchar(200) not null,
    fingerprint           varchar(600),
    submission_count      integer not null default 0,
    submitted_at          timestamp(6) with time zone,
    last_decision_at      timestamp(6) with time zone,
    last_decision_reason  text,
    last_decided_by       uuid references user_accounts (id),
    reviewer_id           uuid references user_accounts (id),
    suspected_duplicate   boolean not null default false,
    deleted_at            timestamp(6) with time zone,
    version               bigint  not null default 0,
    created_at            timestamp(6) with time zone not null,
    updated_at            timestamp(6) with time zone not null
);

create index ix_dossiers_student_type_status on dossiers (student_id, dossier_type, status) where deleted_at is null;
create index ix_dossiers_status_submitted on dossiers (status, submitted_at) where deleted_at is null;
create index ix_dossiers_decision on dossiers (last_decision_at) where deleted_at is null;

create table certifications (
    id              uuid primary key references dossiers (id),
    issuer          varchar(200),
    domain          varchar(150),
    obtained_at     date,
    duration_hours  integer,
    expires_at      date,
    description     text
);

create table internships (
    id               uuid primary key references dossiers (id),
    organization     varchar(200),
    department       varchar(150),
    start_date       date,
    end_date         date,
    missions         text,
    skills           text,
    supervisor_name  varchar(150)
);

create table documents (
    id                 uuid primary key,
    dossier_id         uuid not null references dossiers (id),
    kind               varchar(40)  not null,
    original_filename  varchar(200) not null,
    storage_key        varchar(300) not null unique,
    content_type       varchar(100) not null,
    size_bytes         bigint not null,
    sha256             varchar(64) not null,
    uploaded_by        uuid not null references user_accounts (id),
    active             boolean not null,
    replaced_at        timestamp(6) with time zone,
    created_at         timestamp(6) with time zone not null,
    updated_at         timestamp(6) with time zone not null
);

create unique index ux_documents_active_kind on documents (dossier_id, kind) where active;
create index ix_documents_sha256 on documents (sha256) where active;

create table dossier_events (
    id           uuid primary key,
    dossier_id   uuid not null references dossiers (id),
    student_id   uuid not null references students (id),
    action       varchar(40) not null,
    from_status  varchar(20),
    to_status    varchar(20),
    reason       text,
    actor_id     uuid references user_accounts (id),
    actor_role   varchar(20),
    snapshot     jsonb,
    created_at   timestamp(6) with time zone not null,
    updated_at   timestamp(6) with time zone not null
);

create index ix_dossier_events_dossier on dossier_events (dossier_id, created_at);
create index ix_dossier_events_created on dossier_events (created_at);

create table eligibility_settings (
    id          smallint primary key check (id = 1),
    threshold   integer not null check (threshold > 0),
    updated_by  uuid references user_accounts (id),
    updated_at  timestamp(6) with time zone not null
);

insert into eligibility_settings (id, threshold, updated_by, updated_at) values (1, 4, null, now());

create table student_eligibility (
    student_id                uuid primary key references students (id),
    validated_certifications  integer not null default 0,
    validated_internships     integer not null default 0,
    validated_total           integer not null default 0,
    pending_certifications    integer not null default 0,
    pending_internships       integer not null default 0,
    pending_total             integer not null default 0,
    incomplete_dossiers       integer not null default 0,
    threshold                 integer not null,
    remaining                 integer not null,
    status                    varchar(20) not null check (status in ('ELIGIBLE', 'PENDING_REVIEW', 'NOT_ELIGIBLE')),
    computed_at               timestamp(6) with time zone not null
);

create index ix_student_eligibility_status on student_eligibility (status);

create table notifications (
    id          uuid primary key,
    user_id     uuid not null references user_accounts (id) on delete cascade,
    type        varchar(40)  not null,
    title       varchar(200) not null,
    message     text not null,
    dossier_id  uuid references dossiers (id),
    read_at     timestamp(6) with time zone,
    created_at  timestamp(6) with time zone not null,
    updated_at  timestamp(6) with time zone not null
);

create index ix_notifications_user on notifications (user_id, created_at desc);

create table audit_log (
    id           uuid primary key,
    actor_id     uuid,
    actor_email  varchar(190),
    action       varchar(60) not null,
    target_type  varchar(40),
    target_id    varchar(64),
    details      text,
    created_at   timestamp(6) with time zone not null,
    updated_at   timestamp(6) with time zone not null
);

create index ix_audit_log_created on audit_log (created_at desc);
create index ix_audit_log_action on audit_log (action);
