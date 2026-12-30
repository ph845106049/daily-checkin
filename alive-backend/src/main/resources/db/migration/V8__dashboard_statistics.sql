create index idx_event_date_status on safety_event(event_date, status);
create index idx_notification_type_status on notification_task(business_type, send_status);
