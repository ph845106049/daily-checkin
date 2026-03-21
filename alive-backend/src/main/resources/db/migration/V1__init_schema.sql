create table user_account (
    id bigint auto_increment primary key,
    mobile varchar(32) not null,
    mobile_masked varchar(32) not null,
    password_hash varchar(255) not null,
    display_name varchar(64) not null,
    status varchar(32) not null,
    language_code varchar(16) not null,
    timezone varchar(64) not null,
    created_at datetime not null,
    updated_at datetime not null,
    constraint uk_user_account_mobile unique (mobile)
);

create table guardian_binding (
    id bigint auto_increment primary key,
    user_id bigint not null,
    guardian_name varchar(64) not null,
    relation_type varchar(32) not null,
    mobile varchar(32) not null,
    mobile_masked varchar(32) not null,
    status varchar(32) not null,
    verified_at datetime null,
    created_at datetime not null,
    updated_at datetime not null,
    constraint fk_guardian_user_id foreign key (user_id) references user_account(id)
);

create table checkin_record (
    id bigint auto_increment primary key,
    user_id bigint not null,
    checkin_date date not null,
    checkin_time datetime not null,
    timezone varchar(64) not null,
    message_text varchar(500) null,
    created_at datetime not null,
    updated_at datetime not null,
    constraint uk_checkin_user_date unique (user_id, checkin_date),
    constraint fk_checkin_user_id foreign key (user_id) references user_account(id)
);

create table safety_event (
    id bigint auto_increment primary key,
    user_id bigint not null,
    event_date date not null,
    missed_days int not null,
    trigger_type varchar(32) not null,
    status varchar(32) not null,
    latest_checkin_at datetime null,
    assigned_admin_id bigint null,
    closed_at datetime null,
    created_at datetime not null,
    updated_at datetime not null,
    constraint fk_event_user_id foreign key (user_id) references user_account(id)
);

create table notification_task (
    id bigint auto_increment primary key,
    business_type varchar(32) not null,
    business_id bigint not null,
    receiver_type varchar(32) not null,
    receiver_target varchar(255) not null,
    channel varchar(32) not null,
    locale varchar(16) not null,
    template_code varchar(64) not null,
    template_params varchar(2000) null,
    send_status varchar(32) not null,
    provider_message_id varchar(128) null,
    retry_count int not null,
    sent_at datetime null,
    created_at datetime not null,
    updated_at datetime not null
);

create index idx_guardian_user_status on guardian_binding(user_id, status);
create index idx_checkin_user_time on checkin_record(user_id, checkin_time);
create index idx_event_user_status on safety_event(user_id, status);
create index idx_notification_business on notification_task(business_type, business_id);
