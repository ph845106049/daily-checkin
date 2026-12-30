-- Nullable for safety events and legacy reminder rows, which use created_at.
alter table notification_task add column reminder_date date null;
create unique index uk_notification_reminder
    on notification_task(business_type, business_id, reminder_date, template_code);
create index idx_notification_dispatch on notification_task(send_status, retry_count, created_at, id);
create index idx_user_scan on user_account(status, id);
