create table usage_events (
    id uuid primary key,
    project varchar(120) not null,
    provider varchar(60) not null,
    model varchar(120) not null,
    prompt_tokens integer not null,
    completion_tokens integer not null,
    cached_prompt_tokens integer not null,
    system_prompt_tokens integer not null,
    prompt_hash varchar(128),
    prompt_simhash bigint,
    estimated_cost_usd numeric(18, 8) not null,
    priced_with_default boolean not null,
    occurred_at timestamp(6) with time zone not null,
    ingested_at timestamp(6) with time zone not null,
    request_id varchar(120)
);

create index idx_usage_project_time on usage_events (project, occurred_at);
create index idx_usage_occurred on usage_events (occurred_at);
alter table usage_events add constraint uk_usage_project_request unique (project, request_id);

create table waste_alerts (
    id uuid primary key,
    rule_code varchar(40) not null,
    severity varchar(20) not null,
    message varchar(2000) not null,
    usage_event_id uuid not null references usage_events (id),
    project varchar(120) not null,
    model varchar(120) not null,
    estimated_waste_usd numeric(18, 8) not null,
    status varchar(20) not null,
    occurred_at timestamp(6) with time zone not null,
    created_at timestamp(6) with time zone not null,
    acknowledged_at timestamp(6) with time zone
);

create index idx_alert_event on waste_alerts (usage_event_id);
create index idx_alert_status on waste_alerts (status, created_at);
create index idx_alert_occurred on waste_alerts (occurred_at);

create table spend_digests (
    id uuid primary key,
    period varchar(20) not null,
    period_start date not null,
    range_start timestamp(6) with time zone not null,
    range_end timestamp(6) with time zone not null,
    call_count bigint not null,
    prompt_tokens bigint not null,
    completion_tokens bigint not null,
    cached_prompt_tokens bigint not null,
    estimated_cost_usd numeric(18, 8) not null,
    estimated_waste_usd numeric(18, 8) not null,
    alert_count bigint not null,
    generated_at timestamp(6) with time zone not null,
    constraint uk_digest_period unique (period, period_start)
);

create table spend_digest_slices (
    id uuid primary key,
    digest_id uuid not null references spend_digests (id) on delete cascade,
    dimension varchar(20) not null,
    slice_key varchar(120) not null,
    call_count bigint not null,
    estimated_cost_usd numeric(18, 8) not null,
    estimated_waste_usd numeric(18, 8) not null
);

create index idx_digest_slice on spend_digest_slices (digest_id);

create table notification_outbox (
    id uuid primary key,
    channel varchar(20) not null,
    destination varchar(500) not null,
    subject varchar(200) not null,
    body varchar(8000) not null,
    status varchar(20) not null,
    error_message varchar(1000),
    created_at timestamp(6) with time zone not null
);

create index idx_outbox_created on notification_outbox (created_at);
